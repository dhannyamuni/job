package com.tnblogspud.com.data.repository

import com.tnblogspud.com.data.api.BlogspudApiService
import com.tnblogspud.com.data.api.Candidate
import com.tnblogspud.com.data.api.Employer
import com.tnblogspud.com.data.api.JobFilterItem
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.data.api.PaginatedData
import com.tnblogspud.com.data.api.RetrofitClient
import com.tnblogspud.com.data.api.WpCandidateResponse
import com.tnblogspud.com.data.api.WpEmployerResponse
import com.tnblogspud.com.data.api.WpJobResponse
import com.tnblogspud.com.data.api.WpParserUtils
import com.tnblogspud.com.data.api.WpRendered
import com.tnblogspud.com.data.api.WpSearchEmployerResult
import com.tnblogspud.com.data.api.WpSearchJobResult
import com.tnblogspud.com.data.db.BookmarkDao
import com.tnblogspud.com.data.db.BookmarkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

/**
 * Repository coordinating WordPress REST API data from:
 * 1. https://blogspud.com/wp-json/wp/v2/job_listing
 * 2. https://blogspud.com/wp-json/wp/v2/employer
 * 3. https://blogspud.com/wp-json/wp/v2/candidate
 */
class BlogspudRepository(
    private val apiService: BlogspudApiService,
    private val bookmarkDao: BookmarkDao
) {
    val bookmarksFlow: Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()

    private data class CachedPageMeta(
        val totalCount: Int,
        val totalPages: Int,
        val hasMore: Boolean
    )

    // In-memory caches for fast transitions
    private val jobsCache = ConcurrentHashMap<String, MutableList<JobListing>>()
    private val jobsCacheMeta = ConcurrentHashMap<String, CachedPageMeta>()
    private val employersCache = ConcurrentHashMap<String, MutableList<Employer>>()
    private val employersCacheMeta = ConcurrentHashMap<String, CachedPageMeta>()
    private val candidatesCache = ConcurrentHashMap<String, MutableList<Candidate>>()
    private val candidatesCacheMeta = ConcurrentHashMap<String, CachedPageMeta>()

    private val masterJobsMap = ConcurrentHashMap<Long, JobListing>()
    private val masterEmployersMap = ConcurrentHashMap<Long, Employer>()
    private val masterCandidatesMap = ConcurrentHashMap<Long, Candidate>()

    @Volatile
    private var allJobsCatalog: List<JobListing>? = null
    @Volatile
    private var allJobsCatalogTimestampMs: Long = 0L

    companion object {
        private const val CATALOG_TTL_MS = 5 * 60 * 1000L
        private const val AUTO_PAGE_SIZE = 100
        private const val MAX_AUTO_PAGES = 50
        private const val PAGE_BATCH_CONCURRENCY = 2
    }

    fun getCachedJobById(id: Long): JobListing? = masterJobsMap[id]
    fun getCachedEmployerById(id: Long): Employer? = masterEmployersMap[id]
    fun getCachedCandidateById(id: Long): Candidate? = masterCandidatesMap[id]

    // ==========================================
    // 1. JOB LISTINGS (all published jobs via wp/v2/search?subtype=job_listing&_embed=1)
    // ==========================================

    private fun extractTotalCount(headers: okhttp3.Headers, fallback: Int): Int {
        return headers["X-WP-Total"]?.toIntOrNull()
            ?: headers["x-wp-total"]?.toIntOrNull()
            ?: fallback
    }

    private fun extractTotalPages(headers: okhttp3.Headers, fallback: Int = 1): Int {
        return (headers["X-WP-TotalPages"]?.toIntOrNull()
            ?: headers["x-wp-totalpages"]?.toIntOrNull()
            ?: fallback).coerceIn(1, MAX_AUTO_PAGES)
    }

    private fun mergeIntoMasterJobs(jobs: List<JobListing>) {
        jobs.forEach { job ->
            val existingFull = masterJobsMap[job.id]
            masterJobsMap[job.id] = if (existingFull != null && existingFull.contentHtml.isNotBlank()) {
                existingFull
            } else {
                job
            }
        }
    }

    private fun matchesJobFilter(
        job: JobListing,
        locationId: Long?,
        categoryId: Long?,
        jobTypeId: Long?,
        searchQuery: String?
    ): Boolean {
        val matchLoc = locationId == null || job.locationIds.contains(locationId)
        val matchCat = categoryId == null || job.categoryIds.contains(categoryId)
        val matchType = jobTypeId == null || job.jobTypeIds.contains(jobTypeId)
        val tokens = searchQuery?.trim()?.split(Regex("\\s+"))?.filter { it.isNotBlank() }.orEmpty()
        val matchSearch = tokens.isEmpty() || tokens.all { token ->
            job.title.contains(token, ignoreCase = true) ||
                job.companyName.contains(token, ignoreCase = true) ||
                job.location.contains(token, ignoreCase = true) ||
                job.category.contains(token, ignoreCase = true) ||
                job.jobType.contains(token, ignoreCase = true) ||
                job.skills.contains(token, ignoreCase = true) ||
                job.experience.contains(token, ignoreCase = true) ||
                job.qualification.contains(token, ignoreCase = true) ||
                job.excerpt.contains(token, ignoreCase = true) ||
                job.locations.any { it.contains(token, ignoreCase = true) } ||
                job.categories.any { it.contains(token, ignoreCase = true) } ||
                job.jobTypes.any { it.contains(token, ignoreCase = true) }
        }
        return matchLoc && matchCat && matchType && matchSearch
    }

    private suspend fun loadAllJobsCatalog(forceRefresh: Boolean): List<JobListing>? {
        val now = System.currentTimeMillis()
        val existing = allJobsCatalog
        if (!forceRefresh && !existing.isNullOrEmpty() && (now - allJobsCatalogTimestampMs) < CATALOG_TTL_MS) {
            return existing
        }

        val cacheHeader = if (forceRefresh) "no-cache" else null
        val primaryResp = try {
            apiService.getJobListings(
                page = 1,
                perPage = AUTO_PAGE_SIZE,
                cacheControl = cacheHeader
            )
        } catch (_: Exception) {
            null
        }

        val usePrimary = primaryResp != null && primaryResp.isSuccessful && !primaryResp.body().isNullOrEmpty()
        val firstRespMapped: List<JobListing>
        val totalPages: Int

        if (usePrimary) {
            firstRespMapped = primaryResp.body().orEmpty().map { mapJob(it) }
            totalPages = extractTotalPages(primaryResp.headers(), 1)
        } else {
            val searchResp = apiService.searchJobListings(
                page = 1,
                perPage = AUTO_PAGE_SIZE,
                cacheControl = cacheHeader
            )
            if (!searchResp.isSuccessful) return null
            firstRespMapped = searchResp.body().orEmpty().map { mapSearchJob(it) }
            totalPages = extractTotalPages(searchResp.headers(), 1)
        }

        val allJobs = mutableListOf<JobListing>()
        allJobs.addAll(firstRespMapped)

        if (totalPages > 1) {
            for (batch in (2..totalPages).chunked(PAGE_BATCH_CONCURRENCY)) {
                val batchResults = coroutineScope {
                    batch.map { p ->
                        async {
                            try {
                                if (usePrimary) {
                                    val resp = apiService.getJobListings(
                                        page = p,
                                        perPage = AUTO_PAGE_SIZE,
                                        cacheControl = cacheHeader
                                    )
                                    if (resp.isSuccessful) {
                                        resp.body().orEmpty().map { mapJob(it) }
                                    } else {
                                        emptyList()
                                    }
                                } else {
                                    val resp = apiService.searchJobListings(
                                        page = p,
                                        perPage = AUTO_PAGE_SIZE,
                                        cacheControl = cacheHeader
                                    )
                                    if (resp.isSuccessful) {
                                        resp.body().orEmpty().map { mapSearchJob(it) }
                                    } else {
                                        emptyList()
                                    }
                                }
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    }.awaitAll()
                }
                batchResults.forEach { allJobs.addAll(it) }
            }
        }

        val distinctJobs = allJobs.distinctBy { it.id }
        mergeIntoMasterJobs(distinctJobs)
        allJobsCatalog = distinctJobs
        allJobsCatalogTimestampMs = System.currentTimeMillis()
        return distinctJobs
    }

    /**
     * Automatically paginates through all available WordPress pages (1..X-WP-TotalPages)
     * using /wp-json/wp/v2/search?subtype=job_listing&_embed=1 (falling back to /wp/v2/job_listing)
     * so all 295+ live jobs are retrieved progressively:
     * - Page 1 emits immediately for fast UI display.
     * - Remaining pages 2..totalPages load automatically in batched background requests
     *   and emit deduplicated cumulative lists until every vacancy is loaded.
     */
    fun getJobListingsAutoPaginated(
        searchQuery: String? = null,
        locationId: Long? = null,
        categoryId: Long? = null,
        jobTypeId: Long? = null,
        forceRefresh: Boolean = false,
        perPage: Int = AUTO_PAGE_SIZE
    ): Flow<Result<PaginatedData<JobListing>>> = flow {
        val cleanSearch = if (!searchQuery.isNullOrBlank()) searchQuery.trim() else null
        val activeLocId = locationId?.takeIf { it > 0 }
        val activeCatId = categoryId?.takeIf { it > 0 }
        val activeTypeId = jobTypeId?.takeIf { it > 0 }
        val hasTaxonomyFilter = activeLocId != null || activeCatId != null || activeTypeId != null
        val isUnfilteredCatalog = !hasTaxonomyFilter && cleanSearch == null

        val key = "${cleanSearch?.lowercase() ?: ""}_loc_${activeLocId ?: 0}_cat_${activeCatId ?: 0}_type_${activeTypeId ?: 0}"
        val previousCached = jobsCache[key]?.toList()
        val previousMeta = jobsCacheMeta[key]

        // Serve complete cached result immediately if fresh and not forcing refresh
        if (!forceRefresh && !previousCached.isNullOrEmpty() && previousMeta != null && !previousMeta.hasMore) {
            emit(
                Result.success(
                    PaginatedData(
                        items = previousCached,
                        page = previousMeta.totalPages.coerceAtLeast(1),
                        totalCount = previousMeta.totalCount,
                        totalPages = previousMeta.totalPages,
                        hasMore = false
                    )
                )
            )
            return@flow
        }

        val effectivePerPage = perPage.coerceIn(1, 100)
        val cacheHeader = if (forceRefresh) "no-cache" else null

        try {
            // Fast path when taxonomy filter is active and we already have a fresh full catalog in memory
            if (hasTaxonomyFilter && !forceRefresh) {
                val cachedCatalog = allJobsCatalog
                if (!cachedCatalog.isNullOrEmpty() && (System.currentTimeMillis() - allJobsCatalogTimestampMs) < CATALOG_TTL_MS) {
                    val filtered = cachedCatalog.filter {
                        matchesJobFilter(it, activeLocId, activeCatId, activeTypeId, cleanSearch)
                    }
                    jobsCache[key] = filtered.toMutableList()
                    jobsCacheMeta[key] = CachedPageMeta(filtered.size, 1, false)
                    emit(
                        Result.success(
                            PaginatedData(
                                items = filtered,
                                page = 1,
                                totalCount = filtered.size,
                                totalPages = 1,
                                hasMore = false
                            )
                        )
                    )
                    return@flow
                }
            }

            // When taxonomy filters are active, paginate through the full catalog (search=null on API,
            // then filter client-side across all pages) so we never miss matching jobs beyond page 1.
            val apiSearchParam = if (hasTaxonomyFilter) null else cleanSearch

            // Primary path: /wp/v2/job_listing returns all published vacancies WITH full content,
            // excerpt, and taxonomy metas (omitting _embed for fast, lightweight pagination).
            val primaryPage1Resp = try {
                apiService.getJobListings(
                    page = 1,
                    perPage = effectivePerPage,
                    search = apiSearchParam,
                    cacheControl = cacheHeader
                )
            } catch (_: Exception) {
                null
            }

            if (primaryPage1Resp != null && primaryPage1Resp.isSuccessful && !primaryPage1Resp.body().isNullOrEmpty()) {
                val page1Raw = primaryPage1Resp.body().orEmpty().map { mapJob(it) }
                val serverTotal = extractTotalCount(primaryPage1Resp.headers(), page1Raw.size)
                val totalPages = extractTotalPages(primaryPage1Resp.headers(), 1)
                mergeIntoMasterJobs(page1Raw)

                val allAccumulated = LinkedHashMap<Long, JobListing>()
                page1Raw.forEach { allAccumulated[it.id] = it }

                val initialList = if (hasTaxonomyFilter) {
                    allAccumulated.values.filter {
                        matchesJobFilter(it, activeLocId, activeCatId, activeTypeId, cleanSearch)
                    }
                } else {
                    allAccumulated.values.toList()
                }

                val hasMoreAfterPage1 = totalPages > 1
                val initialTotalCount = if (hasTaxonomyFilter) {
                    initialList.size
                } else {
                    maxOf(serverTotal, initialList.size)
                }

                jobsCache[key] = initialList.toMutableList()
                jobsCacheMeta[key] = CachedPageMeta(initialTotalCount, totalPages, hasMoreAfterPage1)
                emit(
                    Result.success(
                        PaginatedData(
                            items = initialList,
                            page = 1,
                            totalCount = initialTotalCount,
                            totalPages = totalPages,
                            hasMore = hasMoreAfterPage1
                        )
                    )
                )

                var highestPageCompleted = 1
                var stoppedEarly = false
                if (totalPages > 1) {
                    for (batch in (2..totalPages).chunked(PAGE_BATCH_CONCURRENCY)) {
                        val batchResponses = coroutineScope {
                            batch.map { pageNum ->
                                async {
                                    try {
                                        val resp = apiService.getJobListings(
                                            page = pageNum,
                                            perPage = effectivePerPage,
                                            search = apiSearchParam,
                                            cacheControl = cacheHeader
                                        )
                                        Pair(pageNum, resp)
                                    } catch (_: Exception) {
                                        Pair(pageNum, null)
                                    }
                                }
                            }.awaitAll()
                        }

                        var addedAny = false
                        for ((pageNum, resp) in batchResponses.sortedBy { it.first }) {
                            if (resp == null) continue
                            if (resp.isSuccessful) {
                                val mapped = resp.body().orEmpty().map { mapJob(it) }
                                mergeIntoMasterJobs(mapped)
                                mapped.forEach { job ->
                                    if (allAccumulated.putIfAbsent(job.id, job) == null) {
                                        addedAny = true
                                    }
                                }
                                highestPageCompleted = maxOf(highestPageCompleted, pageNum)
                            } else if (resp.code() == 400) {
                                stoppedEarly = true
                                break
                            }
                        }

                        val isFinalBatch = stoppedEarly || batch.last() >= totalPages
                        val currentList = if (hasTaxonomyFilter) {
                            allAccumulated.values.filter {
                                matchesJobFilter(it, activeLocId, activeCatId, activeTypeId, cleanSearch)
                            }
                        } else {
                            allAccumulated.values.toList()
                        }

                        val currentTotalCount = if (hasTaxonomyFilter) {
                            currentList.size
                        } else if (isFinalBatch) {
                            maxOf(currentList.size, if (stoppedEarly) currentList.size else serverTotal)
                        } else {
                            maxOf(serverTotal, currentList.size)
                        }

                        if (isFinalBatch && (isUnfilteredCatalog || hasTaxonomyFilter)) {
                            allJobsCatalog = allAccumulated.values.toList()
                            allJobsCatalogTimestampMs = System.currentTimeMillis()
                        }

                        if (addedAny || isFinalBatch) {
                            jobsCache[key] = currentList.toMutableList()
                            jobsCacheMeta[key] = CachedPageMeta(
                                totalCount = currentTotalCount,
                                totalPages = totalPages,
                                hasMore = !isFinalBatch
                            )
                            emit(
                                Result.success(
                                    PaginatedData(
                                        items = currentList,
                                        page = highestPageCompleted,
                                        totalCount = currentTotalCount,
                                        totalPages = totalPages,
                                        hasMore = !isFinalBatch
                                    )
                                )
                            )
                        }
                        if (stoppedEarly) break
                    }
                } else if (isUnfilteredCatalog || hasTaxonomyFilter) {
                    allJobsCatalog = allAccumulated.values.toList()
                    allJobsCatalogTimestampMs = System.currentTimeMillis()
                }
                return@flow
            }

            // Fallback path: /wp/v2/search?subtype=job_listing&_embed=1
            val firstSearchResp = apiService.searchJobListings(
                page = 1,
                perPage = effectivePerPage,
                search = apiSearchParam,
                cacheControl = cacheHeader
            )

            if (firstSearchResp.isSuccessful) {
                val page1Raw = (firstSearchResp.body() ?: emptyList()).map { mapSearchJob(it) }
                val serverTotal = extractTotalCount(firstSearchResp.headers(), page1Raw.size)
                val totalPages = extractTotalPages(firstSearchResp.headers(), 1)
                mergeIntoMasterJobs(page1Raw)

                val allAccumulated = LinkedHashMap<Long, JobListing>()
                page1Raw.forEach { allAccumulated[it.id] = it }

                val initialList = if (hasTaxonomyFilter) {
                    allAccumulated.values.filter {
                        matchesJobFilter(it, activeLocId, activeCatId, activeTypeId, cleanSearch)
                    }
                } else {
                    allAccumulated.values.toList()
                }

                val hasMoreAfterPage1 = totalPages > 1
                val initialTotalCount = if (hasTaxonomyFilter) {
                    initialList.size
                } else {
                    maxOf(serverTotal, initialList.size)
                }

                jobsCache[key] = initialList.toMutableList()
                jobsCacheMeta[key] = CachedPageMeta(initialTotalCount, totalPages, hasMoreAfterPage1)
                emit(
                    Result.success(
                        PaginatedData(
                            items = initialList,
                            page = 1,
                            totalCount = initialTotalCount,
                            totalPages = totalPages,
                            hasMore = hasMoreAfterPage1
                        )
                    )
                )

                var highestPageCompleted = 1
                var stoppedEarly = false
                if (totalPages > 1) {
                    for (batch in (2..totalPages).chunked(PAGE_BATCH_CONCURRENCY)) {
                        val batchResponses = coroutineScope {
                            batch.map { pageNum ->
                                async {
                                    try {
                                        val resp = apiService.searchJobListings(
                                            page = pageNum,
                                            perPage = effectivePerPage,
                                            search = apiSearchParam,
                                            cacheControl = cacheHeader
                                        )
                                        Pair(pageNum, resp)
                                    } catch (_: Exception) {
                                        Pair(pageNum, null)
                                    }
                                }
                            }.awaitAll()
                        }

                        var addedAny = false
                        for ((pageNum, resp) in batchResponses.sortedBy { it.first }) {
                            if (resp == null) continue
                            if (resp.isSuccessful) {
                                val mapped = (resp.body() ?: emptyList()).map { mapSearchJob(it) }
                                mergeIntoMasterJobs(mapped)
                                mapped.forEach { job ->
                                    if (allAccumulated.putIfAbsent(job.id, job) == null) {
                                        addedAny = true
                                    }
                                }
                                highestPageCompleted = maxOf(highestPageCompleted, pageNum)
                            } else if (resp.code() == 400) {
                                stoppedEarly = true
                                break
                            }
                        }

                        val isFinalBatch = stoppedEarly || batch.last() >= totalPages
                        val currentList = if (hasTaxonomyFilter) {
                            allAccumulated.values.filter {
                                matchesJobFilter(it, activeLocId, activeCatId, activeTypeId, cleanSearch)
                            }
                        } else {
                            allAccumulated.values.toList()
                        }

                        val currentTotalCount = if (hasTaxonomyFilter) {
                            currentList.size
                        } else if (isFinalBatch) {
                            maxOf(currentList.size, if (stoppedEarly) currentList.size else serverTotal)
                        } else {
                            maxOf(serverTotal, currentList.size)
                        }

                        if (isFinalBatch && (isUnfilteredCatalog || hasTaxonomyFilter)) {
                            allJobsCatalog = allAccumulated.values.toList()
                            allJobsCatalogTimestampMs = System.currentTimeMillis()
                        }

                        if (addedAny || isFinalBatch) {
                            jobsCache[key] = currentList.toMutableList()
                            jobsCacheMeta[key] = CachedPageMeta(
                                totalCount = currentTotalCount,
                                totalPages = totalPages,
                                hasMore = !isFinalBatch
                            )
                            emit(
                                Result.success(
                                    PaginatedData(
                                        items = currentList,
                                        page = highestPageCompleted,
                                        totalCount = currentTotalCount,
                                        totalPages = totalPages,
                                        hasMore = !isFinalBatch
                                    )
                                )
                            )
                        }
                        if (stoppedEarly) break
                    }
                } else if (isUnfilteredCatalog || hasTaxonomyFilter) {
                    allJobsCatalog = allAccumulated.values.toList()
                    allJobsCatalogTimestampMs = System.currentTimeMillis()
                }
            } else if (!previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: 1
                emit(Result.success(PaginatedData(previousCached, 1, total, totalPages, false)))
            } else {
                val errCode = primaryPage1Resp?.code() ?: firstSearchResp.code()
                emit(Result.failure(Exception("Failed to load jobs (HTTP $errCode)")))
            }
        } catch (e: Exception) {
            if (!previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: 1
                emit(Result.success(PaginatedData(previousCached, 1, total, totalPages, false)))
            } else {
                emit(Result.failure(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun getJobListings(
        page: Int = 1,
        perPage: Int = 20,
        searchQuery: String? = null,
        locationId: Long? = null,
        categoryId: Long? = null,
        jobTypeId: Long? = null,
        forceRefresh: Boolean = false
    ): Result<PaginatedData<JobListing>> = withContext(Dispatchers.IO) {
        val key = "${searchQuery?.trim()?.lowercase() ?: ""}_loc_${locationId ?: 0}_cat_${categoryId ?: 0}_type_${jobTypeId ?: 0}"
        val previousCached = jobsCache[key]?.toList()
        val previousMeta = jobsCacheMeta[key]
        if (!forceRefresh && page == 1) {
            if (!previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: maxOf(1, (total + perPage - 1) / perPage)
                val hasMore = previousMeta?.hasMore ?: (total > previousCached.size)
                return@withContext Result.success(
                    PaginatedData(
                        items = previousCached,
                        page = 1,
                        totalCount = total,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            }
        }

        try {
            val cleanSearch = if (!searchQuery.isNullOrBlank()) searchQuery.trim() else null
            val cacheHeader = if (forceRefresh) "no-cache" else null
            val activeLocId = locationId?.takeIf { it > 0 }
            val activeCatId = categoryId?.takeIf { it > 0 }
            val activeTypeId = jobTypeId?.takeIf { it > 0 }
            val hasTaxonomyFilter = activeLocId != null || activeCatId != null || activeTypeId != null

            // When taxonomy filters are active, filter across the complete published job catalog (all 295+ jobs)
            // because /wp/v2/job_listing is capped server-side to a small subset.
            if (hasTaxonomyFilter) {
                val catalog = loadAllJobsCatalog(forceRefresh)
                if (!catalog.isNullOrEmpty()) {
                    val filtered = catalog.filter { job ->
                        val matchLoc = activeLocId == null || job.locationIds.contains(activeLocId)
                        val matchCat = activeCatId == null || job.categoryIds.contains(activeCatId)
                        val matchType = activeTypeId == null || job.jobTypeIds.contains(activeTypeId)
                        val matchSearch = cleanSearch == null ||
                            job.title.contains(cleanSearch, ignoreCase = true) ||
                            job.companyName.contains(cleanSearch, ignoreCase = true) ||
                            job.location.contains(cleanSearch, ignoreCase = true) ||
                            job.category.contains(cleanSearch, ignoreCase = true) ||
                            job.locations.any { it.contains(cleanSearch, ignoreCase = true) } ||
                            job.categories.any { it.contains(cleanSearch, ignoreCase = true) }
                        matchLoc && matchCat && matchType && matchSearch
                    }

                    val totalCount = filtered.size
                    val totalPages = if (totalCount == 0) 0 else (totalCount + perPage - 1) / perPage
                    val fromIdx = (page - 1) * perPage
                    val pageItems = if (fromIdx in 0 until totalCount) {
                        filtered.subList(fromIdx, minOf(fromIdx + perPage, totalCount))
                    } else {
                        emptyList()
                    }
                    val hasMore = fromIdx + pageItems.size < totalCount

                    if (page == 1) {
                        jobsCache[key] = pageItems.toMutableList()
                    } else {
                        val currentList = jobsCache.getOrPut(key) { mutableListOf() }
                        synchronized(currentList) {
                            pageItems.forEach { item ->
                                if (currentList.none { it.id == item.id }) {
                                    currentList.add(item)
                                }
                            }
                        }
                    }
                    jobsCacheMeta[key] = CachedPageMeta(totalCount, totalPages, hasMore)
                    return@withContext Result.success(
                        PaginatedData(
                            items = pageItems,
                            page = page,
                            totalCount = totalCount,
                            totalPages = totalPages,
                            hasMore = hasMore
                        )
                    )
                }
            }

            // Primary path: standard /wp/v2/job_listing returns full content, excerpt, and wp:term
            val response = try {
                apiService.getJobListings(
                    page = page,
                    perPage = perPage,
                    search = cleanSearch,
                    locationId = activeLocId,
                    categoryId = activeCatId,
                    jobTypeId = activeTypeId,
                    cacheControl = cacheHeader
                )
            } catch (_: Exception) {
                null
            }

            if (response != null && response.isSuccessful && !response.body().isNullOrEmpty()) {
                val rawList = response.body().orEmpty()
                val totalCount = response.headers()["X-WP-Total"]?.toIntOrNull()
                    ?: response.headers()["x-wp-total"]?.toIntOrNull()
                    ?: rawList.size
                val totalPages = response.headers()["X-WP-TotalPages"]?.toIntOrNull()
                    ?: response.headers()["x-wp-totalpages"]?.toIntOrNull()
                    ?: 1

                val mappedJobs = rawList.map { mapJob(it) }
                mappedJobs.forEach { masterJobsMap[it.id] = it }

                if (page == 1) {
                    jobsCache[key] = mappedJobs.toMutableList()
                } else {
                    val currentList = jobsCache.getOrPut(key) { mutableListOf() }
                    synchronized(currentList) {
                        mappedJobs.forEach { item ->
                            if (currentList.none { it.id == item.id }) {
                                currentList.add(item)
                            }
                        }
                    }
                }

                val hasMore = if (totalPages > 0) page < totalPages else rawList.size >= perPage
                val effectiveTotal = if (totalCount > 0) totalCount else mappedJobs.size
                jobsCacheMeta[key] = CachedPageMeta(
                    totalCount = effectiveTotal,
                    totalPages = totalPages,
                    hasMore = hasMore
                )
                return@withContext Result.success(
                    PaginatedData(
                        items = mappedJobs,
                        page = page,
                        totalCount = effectiveTotal,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            } else if (response?.code() == 400 && page > 1) {
                return@withContext Result.success(PaginatedData(emptyList(), page, 0, maxOf(0, page - 1), false))
            }

            // Fallback path: /wp/v2/search?subtype=job_listing&_embed=1
            val searchResponse = apiService.searchJobListings(
                page = page,
                perPage = perPage,
                search = cleanSearch,
                cacheControl = cacheHeader
            )

            if (searchResponse.isSuccessful) {
                val rawSearchList = searchResponse.body() ?: emptyList()
                val totalCount = searchResponse.headers()["X-WP-Total"]?.toIntOrNull()
                    ?: searchResponse.headers()["x-wp-total"]?.toIntOrNull()
                    ?: rawSearchList.size
                val totalPages = searchResponse.headers()["X-WP-TotalPages"]?.toIntOrNull()
                    ?: searchResponse.headers()["x-wp-totalpages"]?.toIntOrNull()
                    ?: 1

                val mappedJobs = rawSearchList.map { mapSearchJob(it) }
                mappedJobs.forEach { job ->
                    val existingFull = masterJobsMap[job.id]
                    masterJobsMap[job.id] = if (existingFull != null && existingFull.contentHtml.isNotBlank()) {
                        existingFull
                    } else {
                        job
                    }
                }

                if (page == 1) {
                    jobsCache[key] = mappedJobs.toMutableList()
                } else {
                    val currentList = jobsCache.getOrPut(key) { mutableListOf() }
                    synchronized(currentList) {
                        mappedJobs.forEach { item ->
                            if (currentList.none { it.id == item.id }) {
                                currentList.add(item)
                            }
                        }
                    }
                }

                val hasMore = if (totalPages > 0) page < totalPages else rawSearchList.size >= perPage
                val effectiveTotal = if (totalCount > 0) totalCount else mappedJobs.size
                jobsCacheMeta[key] = CachedPageMeta(
                    totalCount = effectiveTotal,
                    totalPages = totalPages,
                    hasMore = hasMore
                )
                Result.success(
                    PaginatedData(
                        items = mappedJobs,
                        page = page,
                        totalCount = effectiveTotal,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            } else if (searchResponse.code() == 400 && page > 1) {
                Result.success(PaginatedData(emptyList(), page, 0, maxOf(0, page - 1), false))
            } else {
                if (page == 1 && !previousCached.isNullOrEmpty()) {
                    val total = previousMeta?.totalCount ?: previousCached.size
                    val totalPages = previousMeta?.totalPages ?: 1
                    val hasMore = previousMeta?.hasMore ?: false
                    Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
                } else {
                    val code = response?.code() ?: searchResponse.code()
                    Result.failure(Exception("Failed to load jobs (HTTP $code)"))
                }
            }
        } catch (e: Exception) {
            if (page == 1 && !previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: 1
                val hasMore = previousMeta?.hasMore ?: false
                Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getJobById(id: Long): Result<JobListing> = withContext(Dispatchers.IO) {
        val cached = masterJobsMap[id]
        if (cached != null && cached.contentHtml.isNotBlank()) {
            return@withContext Result.success(cached)
        }
        try {
            val response = apiService.getJobListingById(id)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val mapped = mapJob(body)
                val merged = if (cached != null) {
                    mapped.copy(
                        companyName = if (mapped.companyName == "Direct Employer" && cached.companyName != "Direct Employer") cached.companyName else mapped.companyName,
                        contactPhone = mapped.contactPhone.ifBlank { cached.contactPhone },
                        contactEmail = mapped.contactEmail.ifBlank { cached.contactEmail }
                    )
                } else {
                    mapped
                }
                masterJobsMap[merged.id] = merged
                Result.success(merged)
            } else if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(Exception("Job not found"))
            }
        } catch (e: Exception) {
            if (cached != null) Result.success(cached) else Result.failure(e)
        }
    }

    // ==========================================
    // 1b. JOB TAXONOMY FILTERS
    // ==========================================

    private fun isNoisyTaxonomyName(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.length < 2) return true
        // Skip pure digits / punctuation (e.g. "255", "641603") or markdown/banner noise ("*Freshers*", "— Staff Wanted —")
        if (trimmed.all { !it.isLetter() }) return true
        if (trimmed.startsWith("*") || trimmed.startsWith("—") || trimmed.startsWith("(") || trimmed.startsWith("-")) return true
        return false
    }

    private suspend fun fetchAllTaxonomyTerms(
        maxPages: Int = 15,
        fetcher: suspend (page: Int) -> retrofit2.Response<List<com.tnblogspud.com.data.api.WpTerm>>
    ): List<JobFilterItem> {
        val firstResp = fetcher(1)
        if (!firstResp.isSuccessful || firstResp.body() == null) return emptyList()

        val allTerms = LinkedHashMap<Long, JobFilterItem>()
        fun addTerms(raw: List<com.tnblogspud.com.data.api.WpTerm>) {
            raw.forEach { term ->
                val cleanName = WpParserUtils.parseHtmlToPlainText(term.name)
                if (cleanName.isNotBlank() && !isNoisyTaxonomyName(cleanName)) {
                    allTerms.putIfAbsent(
                        term.id,
                        JobFilterItem(
                            id = term.id,
                            name = cleanName,
                            slug = term.slug,
                            count = term.count
                        )
                    )
                }
            }
        }

        addTerms(firstResp.body().orEmpty())
        val totalPages = extractTotalPages(firstResp.headers(), 1).coerceAtMost(maxPages)
        if (totalPages > 1) {
            for (pageNum in 2..totalPages) {
                try {
                    val nextResp = fetcher(pageNum)
                    if (nextResp.isSuccessful && nextResp.body() != null) {
                        addTerms(nextResp.body().orEmpty())
                    } else {
                        break
                    }
                } catch (_: Exception) {
                    break
                }
            }
        }

        val sorted = allTerms.values
            .sortedWith(compareByDescending<JobFilterItem> { it.count }.thenBy { it.name })
        val nonEmpty = sorted.filter { it.count > 0 }
        return if (nonEmpty.isNotEmpty()) nonEmpty else sorted
    }

    suspend fun getJobLocations(): Result<List<JobFilterItem>> = withContext(Dispatchers.IO) {
        try {
            val items = fetchAllTaxonomyTerms(maxPages = 10) { page ->
                apiService.getJobLocations(page = page, perPage = 100, hideEmpty = true)
            }
            Result.success(if (items.isNotEmpty()) items else defaultLocations())
        } catch (_: Exception) {
            Result.success(defaultLocations())
        }
    }

    suspend fun getJobCategories(): Result<List<JobFilterItem>> = withContext(Dispatchers.IO) {
        try {
            val jobCategories = fetchAllTaxonomyTerms(maxPages = 15) { page ->
                apiService.getJobCategories(page = page, perPage = 100, hideEmpty = true)
            }
            if (jobCategories.isNotEmpty()) {
                return@withContext Result.success(jobCategories)
            }
            // Fallback to standard WordPress /wp-json/wp/v2/categories endpoint
            val wpCategories = fetchAllTaxonomyTerms(maxPages = 5) { page ->
                apiService.getWordPressCategories(page = page, perPage = 100, hideEmpty = true)
            }
            Result.success(if (wpCategories.isNotEmpty()) wpCategories else defaultIndustries())
        } catch (_: Exception) {
            Result.success(defaultIndustries())
        }
    }

    suspend fun getJobTypes(): Result<List<JobFilterItem>> = withContext(Dispatchers.IO) {
        try {
            val items = fetchAllTaxonomyTerms(maxPages = 3) { page ->
                apiService.getJobTypes(page = page, perPage = 100, hideEmpty = true)
            }
            Result.success(if (items.isNotEmpty()) items else defaultJobTypes())
        } catch (_: Exception) {
            Result.success(defaultJobTypes())
        }
    }

    private fun defaultLocations(): List<JobFilterItem> = listOf(
        JobFilterItem(190, "Tiruppur", "tiruppur", 0),
        JobFilterItem(183, "Coimbatore", "coimbatore", 0),
        JobFilterItem(164, "Chennai", "chennai", 0),
        JobFilterItem(185, "Erode", "erode", 0),
        JobFilterItem(193, "Madurai", "madurai", 0),
        JobFilterItem(175, "Karur", "karur", 0),
        JobFilterItem(187, "Salem", "salem", 0),
        JobFilterItem(191, "Dindigul", "dindigul", 0),
        JobFilterItem(162, "Tamil Nadu", "tamil-nadu", 0),
        JobFilterItem(161, "India", "india", 0)
    )

    private fun defaultIndustries(): List<JobFilterItem> = listOf(
        JobFilterItem(140, "Garments", "garments", 0),
        JobFilterItem(142, "Production", "production", 0),
        JobFilterItem(141, "Merchandiser", "merchandiser", 0),
        JobFilterItem(143, "Quality Control", "quality-control", 0),
        JobFilterItem(160, "HR & Administration", "hr-administration", 0),
        JobFilterItem(152, "Fabric", "fabric", 0),
        JobFilterItem(144, "Garment Cutting", "garment-cutting", 0),
        JobFilterItem(146, "Garment Finishing", "garment-finishing", 0)
    )

    private fun defaultJobTypes(): List<JobFilterItem> = listOf(
        JobFilterItem(67, "Full Time", "full-time", 0),
        JobFilterItem(139, "Piece Rate Pay | Contract", "contract", 0)
    )

    // ==========================================
    // 2. EMPLOYERS (wp-json/wp/v2/employer)
    // ==========================================

    suspend fun getEmployers(
        page: Int = 1,
        perPage: Int = 20,
        searchQuery: String? = null,
        forceRefresh: Boolean = false
    ): Result<PaginatedData<Employer>> = withContext(Dispatchers.IO) {
        val key = (searchQuery?.trim()?.lowercase() ?: "")
        val previousCached = employersCache[key]?.toList()
        val previousMeta = employersCacheMeta[key]
        if (!forceRefresh && page == 1) {
            if (!previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: maxOf(1, (total + perPage - 1) / perPage)
                val hasMore = previousMeta?.hasMore ?: (total > previousCached.size)
                return@withContext Result.success(
                    PaginatedData(
                        items = previousCached,
                        page = 1,
                        totalCount = total,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            }
        }

        try {
            val cleanSearch = if (!searchQuery.isNullOrBlank()) searchQuery.trim() else null
            val cacheHeader = if (forceRefresh) "no-cache" else null

            // Primary path: /wp/v2/employer returns all published companies WITH full content & wp:term
            val response = try {
                apiService.getEmployers(
                    page = page,
                    perPage = perPage,
                    search = cleanSearch,
                    cacheControl = cacheHeader
                )
            } catch (_: Exception) {
                null
            }

            if (response != null && response.isSuccessful && !response.body().isNullOrEmpty()) {
                val rawList = response.body().orEmpty()
                val totalCount = response.headers()["X-WP-Total"]?.toIntOrNull()
                    ?: response.headers()["x-wp-total"]?.toIntOrNull()
                    ?: rawList.size
                val totalPages = response.headers()["X-WP-TotalPages"]?.toIntOrNull()
                    ?: response.headers()["x-wp-totalpages"]?.toIntOrNull()
                    ?: 1

                val mappedEmployers = rawList.map { mapEmployer(it) }
                mappedEmployers.forEach { masterEmployersMap[it.id] = it }

                if (page == 1) {
                    employersCache[key] = mappedEmployers.toMutableList()
                } else {
                    val currentList = employersCache.getOrPut(key) { mutableListOf() }
                    synchronized(currentList) {
                        mappedEmployers.forEach { item ->
                            if (currentList.none { it.id == item.id }) {
                                currentList.add(item)
                            }
                        }
                    }
                }

                val hasMore = if (totalPages > 0) page < totalPages else rawList.size >= perPage
                val effectiveTotal = if (totalCount > 0) totalCount else mappedEmployers.size
                employersCacheMeta[key] = CachedPageMeta(
                    totalCount = effectiveTotal,
                    totalPages = totalPages,
                    hasMore = hasMore
                )
                return@withContext Result.success(
                    PaginatedData(
                        items = mappedEmployers,
                        page = page,
                        totalCount = effectiveTotal,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            } else if (response?.code() == 400 && page > 1) {
                return@withContext Result.success(PaginatedData(emptyList(), page, 0, maxOf(0, page - 1), false))
            }

            // Fallback path: /wp/v2/search?subtype=employer&_embed=1
            val searchResp = apiService.searchEmployers(
                page = page,
                perPage = perPage,
                search = cleanSearch,
                cacheControl = cacheHeader
            )

            if (searchResp.isSuccessful) {
                val rawSearchList = searchResp.body() ?: emptyList()
                val totalCount = searchResp.headers()["X-WP-Total"]?.toIntOrNull()
                    ?: searchResp.headers()["x-wp-total"]?.toIntOrNull()
                    ?: rawSearchList.size
                val totalPages = searchResp.headers()["X-WP-TotalPages"]?.toIntOrNull()
                    ?: searchResp.headers()["x-wp-totalpages"]?.toIntOrNull()
                    ?: 1

                val mappedEmployers = rawSearchList.map { mapSearchEmployer(it) }
                mappedEmployers.forEach { emp ->
                    val existingFull = masterEmployersMap[emp.id]
                    masterEmployersMap[emp.id] = if (existingFull != null && existingFull.contentHtml.isNotBlank()) {
                        existingFull
                    } else {
                        emp
                    }
                }

                if (page == 1) {
                    employersCache[key] = mappedEmployers.toMutableList()
                } else {
                    val currentList = employersCache.getOrPut(key) { mutableListOf() }
                    synchronized(currentList) {
                        mappedEmployers.forEach { item ->
                            if (currentList.none { it.id == item.id }) {
                                currentList.add(item)
                            }
                        }
                    }
                }

                val hasMore = if (totalPages > 0) page < totalPages else rawSearchList.size >= perPage
                val effectiveTotal = if (totalCount > 0) totalCount else mappedEmployers.size
                employersCacheMeta[key] = CachedPageMeta(
                    totalCount = effectiveTotal,
                    totalPages = totalPages,
                    hasMore = hasMore
                )
                Result.success(
                    PaginatedData(
                        items = mappedEmployers,
                        page = page,
                        totalCount = effectiveTotal,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            } else if (searchResp.code() == 400 && page > 1) {
                Result.success(PaginatedData(emptyList(), page, 0, maxOf(0, page - 1), false))
            } else {
                if (page == 1 && !previousCached.isNullOrEmpty()) {
                    val total = previousMeta?.totalCount ?: previousCached.size
                    val totalPages = previousMeta?.totalPages ?: 1
                    val hasMore = previousMeta?.hasMore ?: false
                    Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
                } else {
                    val code = response?.code() ?: searchResp.code()
                    Result.failure(Exception("Failed to load employers (HTTP $code)"))
                }
            }
        } catch (e: Exception) {
            if (page == 1 && !previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: 1
                val hasMore = previousMeta?.hasMore ?: false
                Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getEmployerById(id: Long): Result<Employer> = withContext(Dispatchers.IO) {
        val cached = masterEmployersMap[id]
        if (cached != null && cached.contentHtml.isNotBlank()) {
            return@withContext Result.success(cached)
        }
        try {
            val response = apiService.getEmployerById(id)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val employer = mapEmployer(body)
                masterEmployersMap[employer.id] = employer
                Result.success(employer)
            } else if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(Exception("Employer not found"))
            }
        } catch (e: Exception) {
            if (cached != null) Result.success(cached) else Result.failure(e)
        }
    }

    // ==========================================
    // 3. CANDIDATES (wp-json/wp/v2/candidate)
    // ==========================================

    suspend fun getCandidates(
        page: Int = 1,
        perPage: Int = 20,
        searchQuery: String? = null,
        forceRefresh: Boolean = false
    ): Result<PaginatedData<Candidate>> = withContext(Dispatchers.IO) {
        val key = (searchQuery?.trim()?.lowercase() ?: "")
        val previousCached = candidatesCache[key]?.toList()
        val previousMeta = candidatesCacheMeta[key]
        if (!forceRefresh && page == 1) {
            if (!previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: maxOf(1, (total + perPage - 1) / perPage)
                val hasMore = previousMeta?.hasMore ?: (total > previousCached.size)
                return@withContext Result.success(
                    PaginatedData(
                        items = previousCached,
                        page = 1,
                        totalCount = total,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            }
        }

        try {
            val cleanSearch = if (!searchQuery.isNullOrBlank()) searchQuery.trim() else null
            val cacheHeader = if (forceRefresh) "no-cache" else null

            val response = apiService.getCandidates(
                page = page,
                perPage = perPage,
                search = cleanSearch,
                cacheControl = cacheHeader
            )

            if (response.isSuccessful) {
                val rawList = response.body() ?: emptyList()
                val totalCount = response.headers()["X-WP-Total"]?.toIntOrNull()
                    ?: response.headers()["x-wp-total"]?.toIntOrNull()
                    ?: rawList.size
                val totalPages = response.headers()["X-WP-TotalPages"]?.toIntOrNull()
                    ?: response.headers()["x-wp-totalpages"]?.toIntOrNull()
                    ?: 1

                val mappedCandidates = rawList.map { mapCandidate(it) }
                mappedCandidates.forEach { masterCandidatesMap[it.id] = it }

                if (page == 1) {
                    candidatesCache[key] = mappedCandidates.toMutableList()
                } else {
                    val currentList = candidatesCache.getOrPut(key) { mutableListOf() }
                    synchronized(currentList) {
                        mappedCandidates.forEach { item ->
                            if (currentList.none { it.id == item.id }) {
                                currentList.add(item)
                            }
                        }
                    }
                }

                val hasMore = if (totalPages > 0) page < totalPages else rawList.size >= perPage
                val effectiveTotal = if (totalCount > 0) totalCount else mappedCandidates.size
                candidatesCacheMeta[key] = CachedPageMeta(
                    totalCount = effectiveTotal,
                    totalPages = totalPages,
                    hasMore = hasMore
                )
                Result.success(
                    PaginatedData(
                        items = mappedCandidates,
                        page = page,
                        totalCount = effectiveTotal,
                        totalPages = totalPages,
                        hasMore = hasMore
                    )
                )
            } else if (response.code() == 400 && page > 1) {
                Result.success(PaginatedData(emptyList(), page, 0, maxOf(0, page - 1), false))
            } else {
                if (page == 1 && !previousCached.isNullOrEmpty()) {
                    val total = previousMeta?.totalCount ?: previousCached.size
                    val totalPages = previousMeta?.totalPages ?: 1
                    val hasMore = previousMeta?.hasMore ?: false
                    Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
                } else {
                    Result.failure(Exception("Failed to load candidates (HTTP ${response.code()})"))
                }
            }
        } catch (e: Exception) {
            if (page == 1 && !previousCached.isNullOrEmpty()) {
                val total = previousMeta?.totalCount ?: previousCached.size
                val totalPages = previousMeta?.totalPages ?: 1
                val hasMore = previousMeta?.hasMore ?: false
                Result.success(PaginatedData(previousCached, 1, total, totalPages, hasMore))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getCandidateById(id: Long): Result<Candidate> = withContext(Dispatchers.IO) {
        masterCandidatesMap[id]?.let { return@withContext Result.success(it) }
        try {
            val response = apiService.getCandidateById(id)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val candidate = mapCandidate(body)
                masterCandidatesMap[candidate.id] = candidate
                Result.success(candidate)
            } else {
                Result.failure(Exception("Candidate not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // MAPPERS
    // ==========================================

    private fun extractMetaTaxonomy(metas: Map<String, Any?>?, key: String): Pair<Set<Long>, List<String>> {
        val raw = metas?.get(key) ?: return Pair(emptySet(), emptyList())
        val ids = linkedSetOf<Long>()
        val names = mutableListOf<String>()
        when (raw) {
            is Map<*, *> -> {
                raw.forEach { (k, v) ->
                    k?.toString()?.toLongOrNull()?.let { ids.add(it) }
                    val cleanName = WpParserUtils.parseHtmlToPlainText(v?.toString())
                    if (cleanName.isNotBlank()) names.add(cleanName)
                }
            }
            is List<*> -> {
                raw.forEach { item ->
                    val cleanName = WpParserUtils.parseHtmlToPlainText(item?.toString())
                    if (cleanName.isNotBlank()) names.add(cleanName)
                }
            }
            is String -> {
                val cleanName = WpParserUtils.parseHtmlToPlainText(raw)
                if (cleanName.isNotBlank()) names.add(cleanName)
            }
        }
        return Pair(ids, names.distinct())
    }

    internal fun mapSearchJob(result: WpSearchJobResult): JobListing {
        val embeddedJob = result.embedded?.selfItems?.firstOrNull()
        val dto = embeddedJob ?: WpJobResponse(
            id = result.id,
            title = WpRendered(result.title),
            link = result.url
        )
        return mapJob(dto)
    }

    internal fun mapSearchEmployer(result: WpSearchEmployerResult): Employer {
        val embeddedEmp = result.embedded?.selfItems?.firstOrNull()
        val dto = embeddedEmp ?: WpEmployerResponse(
            id = result.id,
            title = WpRendered(result.title),
            link = result.url
        )
        return mapEmployer(dto)
    }

    private fun normalizeEmployerName(rawName: String?): String {
        val decoded = WpParserUtils.parseHtmlToPlainText(rawName).trim().trimEnd(':')
        return if (WpParserUtils.isPlaceholderEmployerName(decoded)) {
            "Direct Employer"
        } else {
            decoded
        }
    }

    internal fun mapJob(dto: WpJobResponse): JobListing {
        val cleanTitle = WpParserUtils.parseHtmlToPlainText(dto.title.rendered).ifBlank { "Job Opportunity" }
        val rawContent = dto.content.rendered
        val cleanContentHtml = WpParserUtils.cleanHtmlContent(rawContent)
        val plainContent = WpParserUtils.parseHtmlToPlainText(cleanContentHtml)
        val image = WpParserUtils.extractFeaturedImageUrl(dto.embedded)
            ?: WpParserUtils.sanitizeImageUrl(dto.metas?.get("_job_featured_image") as? String)
        val formattedDate = WpParserUtils.formatRelativeDate(dto.date)

        // 1. Phone extraction with top priority to explicit fields, meta, and fallback to regex
        val phoneCandidates = listOfNotNull(
            dto.jobApplyPhone?.ifBlank { null },
            dto.jobPhone?.ifBlank { null },
            dto.phone?.ifBlank { null },
            dto.contactPhone?.ifBlank { null },
            dto.underContactPhone?.ifBlank { null }
        )
        val phone = phoneCandidates.firstOrNull()
            ?: (dto.meta?.get("_job_phone") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("_job_apply_phone") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("_contact_phone") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("phone") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("contact_phone") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("contact_number") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_phone") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_apply_phone") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_contact_phone") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("phone") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("contact_phone") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("contact_number") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstPhone(rawContent)

        // 2. Apply online URL extraction
        val jobPageUrl = WpParserUtils.normalizeHttpsUrl(dto.link.ifBlank { "https://blogspud.com/job/${dto.slug}/" })
        val directApplyList = listOf(
            dto.applyOnline,
            dto.underApplyOnline,
            dto.jobApplyOnline,
            dto.jobApplyUrl,
            dto.application,
            dto.applicationUrl,
            dto.jobApplicationUrl
        )
        val applyOnlineUrl = WpParserUtils.extractApplyOnlineUrl(
            directCandidates = directApplyList,
            meta = dto.meta,
            metas = dto.metas,
            contentHtml = rawContent,
            jobPageUrl = jobPageUrl
        )

        val email = dto.jobApplyEmail?.ifBlank { null }
            ?: (dto.meta?.get("_job_apply_email") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_apply_email") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstEmail(rawContent)

        val isVerified = (dto.meta?.get("_is_verified") == "1" ||
            dto.meta?.get("_job_verified") == "1" ||
            dto.meta?.get("verified") == "1" ||
            dto.metas?.get("_is_verified") == "1" ||
            dto.metas?.get("_job_verified") == "1" ||
            (!dto.employerId.isNullOrBlank() && dto.employerId != "0"))

        val explicitCompany = listOf(
            dto.companyName,
            dto.meta?.get("_company_name") as? String,
            dto.metas?.get("_company_name") as? String
        ).firstOrNull { !WpParserUtils.isPlaceholderEmployerName(it) }

        val contentCompany = WpParserUtils.extractEmployerNameFromContent(rawContent)
        val fallbackMetaCompany = (dto.metas?.get("_job_employer_name") as? String)?.ifBlank { null }

        val rawCompany = explicitCompany ?: contentCompany ?: fallbackMetaCompany
        val company = normalizeEmployerName(rawCompany)

        val allTerms = dto.embedded?.terms?.flatten() ?: emptyList()

        val embeddedLocationTerms = allTerms.filter { it.taxonomy.contains("location", ignoreCase = true) }
        val embeddedCategoryTerms = allTerms.filter {
            it.taxonomy.contains("category", ignoreCase = true) || it.taxonomy.contains("industry", ignoreCase = true)
        }
        val embeddedTypeTerms = allTerms.filter { it.taxonomy.contains("type", ignoreCase = true) }

        val (metaLocIds, metaLocNames) = extractMetaTaxonomy(dto.metas, "_job_location")
        val (metaCatIds, metaCatNames) = extractMetaTaxonomy(dto.metas, "_job_category")
        val (metaTypeIds, metaTypeNames) = extractMetaTaxonomy(dto.metas, "_job_type")

        val locationIds = buildSet {
            embeddedLocationTerms.forEach { if (it.id > 0) add(it.id) }
            addAll(metaLocIds)
        }
        val categoryIds = buildSet {
            embeddedCategoryTerms.forEach { if (it.id > 0) add(it.id) }
            addAll(metaCatIds)
        }
        val jobTypeIds = buildSet {
            embeddedTypeTerms.forEach { if (it.id > 0) add(it.id) }
            addAll(metaTypeIds)
        }

        val locationTerms = (embeddedLocationTerms.map { WpParserUtils.parseHtmlToPlainText(it.name) } + metaLocNames)
            .filter { it.isNotBlank() }
            .distinct()

        val categoryTerms = (embeddedCategoryTerms.map { WpParserUtils.parseHtmlToPlainText(it.name) } + metaCatNames)
            .filter { it.isNotBlank() }
            .distinct()

        val typeTerms = (embeddedTypeTerms.map { WpParserUtils.parseHtmlToPlainText(it.name) } + metaTypeNames)
            .filter { it.isNotBlank() }
            .distinct()

        val specificLocation = locationTerms.firstOrNull {
            !it.equals("India", ignoreCase = true) && !it.equals("Tamil Nadu", ignoreCase = true)
        } ?: locationTerms.firstOrNull { !it.equals("India", ignoreCase = true) }
          ?: locationTerms.firstOrNull()

        val rawLocation = specificLocation
            ?: dto.jobAddress?.ifBlank { null }
            ?: dto.jobCity?.ifBlank { null }
            ?: (dto.meta?.get("_job_address") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_address") as? String)?.ifBlank { null }
        val location = WpParserUtils.parseHtmlToPlainText(rawLocation).ifBlank { "Tiruppur, Tamil Nadu" }

        val rawSalary = dto.jobSalary?.ifBlank { null }
            ?: (dto.meta?.get("_job_salary") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_salary") as? String)?.ifBlank { null }
        val salary = WpParserUtils.formatSalaryToRupees(rawSalary?.let { WpParserUtils.parseHtmlToPlainText(it) })

        val rawDistance = (dto.meta?.get("_job_distance") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_distance") as? String)?.ifBlank { null }
            ?: ""

        val rawExperience = dto.jobExperience?.ifBlank { null }
            ?: (dto.meta?.get("_job_experience") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_experience") as? String)?.ifBlank { null }
        val experience = WpParserUtils.parseHtmlToPlainText(rawExperience).ifBlank { "Experienced / Freshers" }

        val rawQualification = dto.jobQualification?.ifBlank { null }
            ?: (dto.meta?.get("_job_qualification") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_qualification") as? String)?.ifBlank { null }
        val qualification = WpParserUtils.parseHtmlToPlainText(rawQualification)

        val rawSkills = dto.jobSkills?.ifBlank { null }
            ?: (dto.meta?.get("_job_skills") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_skills") as? String)?.ifBlank { null }
        val skills = WpParserUtils.parseHtmlToPlainText(rawSkills)

        val rawJobType = typeTerms.firstOrNull()
            ?: dto.jobType?.ifBlank { null }
            ?: (dto.meta?.get("_job_type") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_type") as? String)?.ifBlank { null }
        val jobType = WpParserUtils.parseHtmlToPlainText(rawJobType)

        // Prefer a specific role/department category over umbrella labels like "Garments"
        // while keeping all categories in job.categories/job.categoryIds for filtering.
        val specificCategory = categoryTerms.firstOrNull {
            !it.equals("Garments", ignoreCase = true) &&
                !it.equals("Garments & Textiles", ignoreCase = true) &&
                !it.equals("Textiles", ignoreCase = true)
        }
        val rawCategory = specificCategory
            ?: categoryTerms.firstOrNull()
            ?: dto.jobIndustry?.ifBlank { null }
            ?: (dto.meta?.get("_job_industry") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("_job_category") as? String)?.ifBlank { null }
            ?: (dto.metas?.get("_job_category") as? String)?.ifBlank { null }
            ?: (dto.meta?.get("job_listing_category") as? String)?.ifBlank { null }
            ?: "Garments & Textiles"
        val category = WpParserUtils.parseHtmlToPlainText(rawCategory)

        val expiryDate = dto.jobExpiryDate?.ifBlank { null }
            ?: (dto.metas?.get("_job_expiry_date") as? String)?.ifBlank { null }
            ?: ""

        return JobListing(
            id = dto.id,
            title = cleanTitle,
            companyName = company,
            companyLogoUrl = image,
            location = location,
            salary = salary,
            jobType = jobType,
            category = category,
            industry = category,
            experience = experience,
            qualification = qualification,
            skills = skills,
            datePosted = formattedDate,
            expiryDate = expiryDate,
            positions = dto.jobPositions ?: "1",
            excerpt = plainContent.take(160),
            contentHtml = cleanContentHtml,
            link = jobPageUrl,
            applyOnlineUrl = applyOnlineUrl,
            applyUrlOrEmail = applyOnlineUrl.ifBlank { email ?: "" },
            contactPhone = phone ?: "",
            contactEmail = email ?: "",
            employerId = dto.employerId ?: "",
            distance = rawDistance,
            isBookmarked = false,
            isVerifiedCompany = isVerified,
            locations = if (locationTerms.isNotEmpty()) locationTerms else listOf(location),
            categories = if (categoryTerms.isNotEmpty()) categoryTerms else listOf(category),
            jobTypes = if (typeTerms.isNotEmpty()) typeTerms else if (jobType.isNotBlank()) listOf(jobType) else emptyList(),
            locationIds = locationIds,
            categoryIds = categoryIds,
            jobTypeIds = jobTypeIds
        )
    }

    private fun mapEmployer(dto: WpEmployerResponse): Employer {
        val cleanName = WpParserUtils.parseHtmlToPlainText(dto.title.rendered).ifBlank { "Employer" }
        val rawContent = dto.content.rendered
        val cleanContentHtml = WpParserUtils.cleanHtmlContent(rawContent)
        val plainContent = WpParserUtils.parseHtmlToPlainText(cleanContentHtml)
        val image = WpParserUtils.extractFeaturedImageUrl(dto.embedded)
            ?: WpParserUtils.sanitizeImageUrl(dto.metas?.get("_employer_featured_image") as? String)
        val formattedDate = WpParserUtils.formatRelativeDate(dto.date)

        val phone = dto.employerPhone?.ifBlank { null }
            ?: (dto.metas?.get("_employer_phone") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstPhone(rawContent)

        val email = dto.employerEmail?.ifBlank { null }
            ?: (dto.metas?.get("_employer_email") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstEmail(rawContent)

        val (_, metaEmpLocs) = extractMetaTaxonomy(dto.metas, "_employer_location")
        val (_, metaEmpCats) = extractMetaTaxonomy(dto.metas, "_employer_category")

        val rawAddress = dto.employerAddress?.ifBlank { null }
            ?: (dto.metas?.get("_employer_address") as? String)?.ifBlank { null }
            ?: metaEmpLocs.firstOrNull { !it.equals("India", ignoreCase = true) && !it.equals("Tamil Nadu", ignoreCase = true) }
            ?: dto.employerLocation?.ifBlank { null }
        val address = WpParserUtils.parseHtmlToPlainText(rawAddress).ifBlank { "Tiruppur, Tamil Nadu" }

        val rawIndustry = dto.employerIndustry?.ifBlank { null }
            ?: (dto.metas?.get("_employer_industry") as? String)?.ifBlank { null }
            ?: metaEmpCats.firstOrNull()
        val industry = WpParserUtils.parseHtmlToPlainText(rawIndustry).ifBlank { "Garment Manufacturing" }

        val rawSize = dto.employerCompanySize?.ifBlank { null }
            ?: (dto.metas?.get("_employer_company_size") as? String)?.ifBlank { null }
        val size = WpParserUtils.parseHtmlToPlainText(rawSize).ifBlank { "Medium" }

        val website = dto.employerWebsite?.ifBlank { null }
            ?: (dto.metas?.get("_employer_website") as? String)?.ifBlank { null }
            ?: ""

        val rawDesc = dto.employerDescription?.ifBlank { null }
            ?: (dto.metas?.get("_employer_description") as? String)?.ifBlank { null }
        val desc = rawDesc?.let { WpParserUtils.parseHtmlToPlainText(it) }?.ifBlank { plainContent } ?: plainContent

        return Employer(
            id = dto.id,
            name = cleanName,
            location = address,
            address = address,
            phone = phone,
            email = email,
            website = website,
            industry = industry,
            companySize = size,
            foundedDate = dto.employerFoundedDate ?: "",
            contentHtml = cleanContentHtml,
            description = desc,
            link = WpParserUtils.normalizeHttpsUrl(dto.link.ifBlank { "https://blogspud.com/employer/${dto.slug}/" }),
            logoUrl = image,
            date = formattedDate,
            isBookmarked = false
        )
    }

    private fun mapCandidate(dto: WpCandidateResponse): Candidate {
        val cleanName = WpParserUtils.parseHtmlToPlainText(dto.title.rendered).ifBlank { "Candidate" }
        val rawContent = dto.content.rendered
        val cleanContentHtml = WpParserUtils.cleanHtmlContent(rawContent)
        val plainContent = WpParserUtils.parseHtmlToPlainText(cleanContentHtml)
        val image = WpParserUtils.extractFeaturedImageUrl(dto.embedded)
        val formattedDate = WpParserUtils.formatRelativeDate(dto.date)

        val phone = dto.candidatePhone?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_phone") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstPhone(rawContent)

        val email = dto.candidateEmail?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_email") as? String)?.ifBlank { null }
            ?: WpParserUtils.extractFirstEmail(rawContent)

        // Try to derive target role from title or explicit meta
        val targetRole = dto.candidateJobTitle?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_job_title") as? String)?.ifBlank { null }
            ?: if (cleanName.contains("–") || cleanName.contains("-")) {
                cleanName.split(Regex("[-–]")).lastOrNull()?.trim() ?: "Professional"
            } else {
                "Job Seeker"
            }

        val displayName = if (cleanName.contains("–") || cleanName.contains("-")) {
            cleanName.split(Regex("[-–]")).firstOrNull()?.trim() ?: cleanName
        } else {
            cleanName
        }

        val location = dto.candidateAddress?.ifBlank { null }
            ?: dto.candidateLocation?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_address") as? String)?.ifBlank { null }
            ?: "Tamil Nadu, India"

        val experience = dto.candidateExperienceTime?.ifBlank { null }
            ?: dto.candidateExperience?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_experience") as? String)?.ifBlank { null }
            ?: "Experienced"

        val qualification = dto.candidateQualification?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_qualification") as? String)?.ifBlank { null }
            ?: ""

        val skills = dto.candidateSkills?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_skills") as? String)?.ifBlank { null }
            ?: ""

        val rawSalary = dto.candidateExpectedSalary?.ifBlank { null }
            ?: dto.candidateSalary?.ifBlank { null }
        val salary = if (!rawSalary.isNullOrBlank()) {
            WpParserUtils.formatSalaryToRupees(WpParserUtils.parseHtmlToPlainText(rawSalary))
        } else {
            "Based on Experience"
        }

        val desc = dto.candidateDescription?.ifBlank { null }
            ?: (dto.metas?.get("_candidate_description") as? String)?.ifBlank { null }
            ?: plainContent

        return Candidate(
            id = dto.id,
            name = displayName,
            targetRole = targetRole,
            location = location,
            address = location,
            phone = phone,
            email = email,
            experience = experience,
            qualification = qualification,
            skills = skills,
            expectedSalary = salary,
            gender = dto.candidateGender ?: "",
            age = dto.candidateAge ?: "",
            contentHtml = cleanContentHtml,
            description = desc,
            link = dto.link.ifBlank { "https://blogspud.com/candidate/${dto.slug}/" },
            photoUrl = image,
            date = formattedDate,
            isBookmarked = false
        )
    }

    // ==========================================
    // BOOKMARKS PERSISTENCE (ROOM)
    // ==========================================

    suspend fun saveJobBookmark(job: JobListing) {
        val entity = BookmarkEntity(
            id = job.id,
            itemType = "JOB",
            title = job.title,
            subtitle = job.companyName,
            location = job.location,
            tagInfo = job.salary.ifBlank { job.jobType },
            imageUrl = WpParserUtils.sanitizeImageUrl(job.companyLogoUrl)
        )
        bookmarkDao.insertBookmark(entity)
    }

    suspend fun saveEmployerBookmark(employer: Employer) {
        val entity = BookmarkEntity(
            id = employer.id,
            itemType = "EMPLOYER",
            title = employer.name,
            subtitle = employer.industry,
            location = employer.location,
            tagInfo = employer.companySize,
            imageUrl = WpParserUtils.sanitizeImageUrl(employer.logoUrl)
        )
        bookmarkDao.insertBookmark(entity)
    }

    suspend fun saveCandidateBookmark(candidate: Candidate) {
        val entity = BookmarkEntity(
            id = candidate.id,
            itemType = "CANDIDATE",
            title = candidate.name,
            subtitle = candidate.targetRole,
            location = candidate.location,
            tagInfo = candidate.experience,
            imageUrl = WpParserUtils.sanitizeImageUrl(candidate.photoUrl)
        )
        bookmarkDao.insertBookmark(entity)
    }

    suspend fun removeBookmark(id: Long, itemType: String) {
        bookmarkDao.deleteBookmark(id, itemType)
    }

    suspend fun isBookmarked(id: Long, itemType: String): Boolean {
        return bookmarkDao.isBookmarkedDirect(id, itemType)
    }

    // ==========================================
    // 4. JOB APPLICATION TO WORDPRESS
    // ==========================================

    suspend fun submitJobApplicationToWordPress(
        job: JobListing,
        fullName: String,
        email: String,
        phone: String,
        experience: String,
        message: String,
        resumeUrl: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val candidateEmail = email.trim()
            val candidateName = fullName.trim()
            val candidatePhone = phone.trim()

            // 1. Fetch job page to grab CMB2 nonce, cookies, and endpoint parameters
            val normalizedJobLink = WpParserUtils.normalizeHttpsUrl(job.link)
            val targetUrl = when {
                normalizedJobLink.startsWith("https://", ignoreCase = true) -> normalizedJobLink
                else -> "https://blogspud.com/?p=${job.id}"
            }

            var pageHtml = ""
            val sessionCookies = mutableListOf<String>()
            try {
                val pageRequest = Request.Builder()
                    .url(targetUrl)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .get()
                    .build()
                RetrofitClient.okHttpClient.newCall(pageRequest).execute().use { resp ->
                    resp.headers("Set-Cookie").forEach { cookie ->
                        val pair = cookie.substringBefore(";").trim()
                        if (pair.isNotBlank()) sessionCookies.add(pair)
                    }
                    pageHtml = resp.body?.string() ?: ""
                }
            } catch (_: Exception) {}

            // Fallback: If pageHtml is empty or doesn't have the nonce, try direct post id URL
            if (!pageHtml.contains("nonce_CMB2php_candidate_register_fields_apply")) {
                try {
                    val fallbackReq = Request.Builder()
                        .url("https://blogspud.com/?p=${job.id}")
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .get()
                        .build()
                    RetrofitClient.okHttpClient.newCall(fallbackReq).execute().use { resp ->
                        resp.headers("Set-Cookie").forEach { cookie ->
                            val pair = cookie.substringBefore(";").trim()
                            if (pair.isNotBlank() && pair !in sessionCookies) sessionCookies.add(pair)
                        }
                        val html = resp.body?.string() ?: ""
                        if (html.isNotBlank()) pageHtml = html
                    }
                } catch (_: Exception) {}
            }

            val cookieHeader = sessionCookies.joinToString("; ")

            // Extract CMB2 nonce for _candidate_register_fields_apply
            val nonceMatch = Regex("""name=["']?nonce_CMB2php_candidate_register_fields_apply["']?\s+value=["']?([a-zA-Z0-9]+)["']?""").find(pageHtml)
                ?: Regex("""nonce_CMB2php_candidate_register_fields_apply[^>]*value=["']?([a-zA-Z0-9]+)["']?""").find(pageHtml)
                ?: Regex(""""ajax_nonce"\s*:\s*"([a-zA-Z0-9]+)"""").find(pageHtml)
            val nonce = nonceMatch?.groupValues?.get(1) ?: ""

            // Build structured candidate information for WordPress
            val applicantDescription = buildString {
                append("Applicant Name: ").append(candidateName).append("\n")
                append("Phone Number: ").append(candidatePhone).append("\n")
                append("Email Address: ").append(candidateEmail).append("\n")
                if (experience.isNotBlank()) {
                    append("Experience / Qualification: ").append(experience.trim()).append("\n")
                }
                if (resumeUrl.isNotBlank()) {
                    append("Resume / Portfolio: ").append(resumeUrl.trim()).append("\n")
                }
                if (message.isNotBlank()) {
                    append("\nCover Note:\n").append(message.trim())
                }
            }

            val nameParts = candidateName.split("\\s+".toRegex())
            val firstName = nameParts.firstOrNull() ?: candidateName
            val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""

            val formBuilder = FormBody.Builder()
                .add("action", "wp_job_board_pro_ajax_register_apply")
                .add("wp_job_board_pro_register_apply_candidate_form", "wp_job_board_pro_register_apply_candidate_form")
                .add("job_id", job.id.toString())
                .add("object_id", job.id.toString())
                .add("post_type", "candidate")
                .add("_candidate_name", candidateName)
                .add("candidate_name", candidateName)
                .add("_candidate_first_name", firstName)
                .add("first_name", firstName)
                .add("_candidate_last_name", lastName)
                .add("last_name", lastName)
                .add("_candidate_email", candidateEmail)
                .add("candidate_email", candidateEmail)
                .add("_candidate_phone", candidatePhone)
                .add("candidate_phone", candidatePhone)
                .add("_candidate_description", applicantDescription)
                .add("candidate_description", applicantDescription)
                .add("_applicant_message", applicantDescription)
                .add("message", applicantDescription)
                .add("terms_and_conditions", "on")
                .add("submit-cmb-register-apply-candidate", "Apply now")

            if (nonce.isNotBlank()) {
                formBuilder.add("nonce_CMB2php_candidate_register_fields_apply", nonce)
            }

            val formBody = formBuilder.build()

            // 2. Submit to WordPress AJAX Endpoint
            val ajaxEndpointUrl = "https://blogspud.com/?wjbp-ajax=wp_job_board_pro_ajax_register_apply&action=wp_job_board_pro_ajax_register_apply"
            val ajaxRequestBuilder = Request.Builder()
                .url(ajaxEndpointUrl)
                .header("Referer", targetUrl)
                .header("Origin", "https://blogspud.com")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .post(formBody)
            if (cookieHeader.isNotBlank()) {
                ajaxRequestBuilder.header("Cookie", cookieHeader)
            }
            val ajaxRequest = ajaxRequestBuilder.build()

            var isRegistered = false
            var serverMessage = ""

            try {
                RetrofitClient.okHttpClient.newCall(ajaxRequest).execute().use { resp ->
                    val respBody = resp.body?.string() ?: ""
                    val isJson = respBody.trim().startsWith("{") && respBody.trim().endsWith("}")

                    if (isJson) {
                        if (respBody.contains("\"status\":true") || respBody.contains("\"status\": true")) {
                            isRegistered = true
                            val msgMatch = Regex(""""msg"\s*:\s*"([^"]+)"""").find(respBody)
                            serverMessage = msgMatch?.groupValues?.get(1) ?: "Application submitted successfully to WordPress!"
                        } else {
                            // WordPress explicitly reported an error
                            val msgMatch = Regex(""""msg"\s*:\s*"([^"]+)"""").find(respBody)
                            val errorFromWp = msgMatch?.groupValues?.get(1) ?: "Application was not accepted by WordPress backend."
                            return@withContext Result.failure(Exception(errorFromWp))
                        }
                    }
                }
            } catch (_: Exception) {}

            // Fallback: Submit to admin-ajax.php if primary wjbp-ajax endpoint failed to respond
            if (!isRegistered) {
                try {
                    val adminAjaxUrl = "https://blogspud.com/wp-admin/admin-ajax.php"
                    val adminRequestBuilder = Request.Builder()
                        .url(adminAjaxUrl)
                        .header("Referer", targetUrl)
                        .header("Origin", "https://blogspud.com")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("Accept", "application/json, text/javascript, */*; q=0.01")
                        .post(formBody)
                    if (cookieHeader.isNotBlank()) {
                        adminRequestBuilder.header("Cookie", cookieHeader)
                    }
                    val adminRequest = adminRequestBuilder.build()

                    RetrofitClient.okHttpClient.newCall(adminRequest).execute().use { resp ->
                        val respBody = resp.body?.string() ?: ""
                        if (respBody.contains("\"status\":true") || respBody.contains("\"status\": true")) {
                            isRegistered = true
                            val msgMatch = Regex(""""msg"\s*:\s*"([^"]+)"""").find(respBody)
                            serverMessage = msgMatch?.groupValues?.get(1) ?: "Application submitted successfully to WordPress!"
                        } else if (respBody.contains("\"status\":false") || respBody.contains("\"status\": false")) {
                            val msgMatch = Regex(""""msg"\s*:\s*"([^"]+)"""").find(respBody)
                            val errorFromWp = msgMatch?.groupValues?.get(1) ?: "Application could not be saved in WordPress backend."
                            return@withContext Result.failure(Exception(errorFromWp))
                        }
                    }
                } catch (_: Exception) {}
            }

            if (isRegistered) {
                // 3. Verification step: verify applicant record in WordPress backend
                var verifiedApplicantId: Long? = null
                try {
                    val verifyReq = Request.Builder()
                        .url("https://blogspud.com/wp-json/wp/v2/job_applicant?per_page=5")
                        .get()
                        .build()
                    RetrofitClient.okHttpClient.newCall(verifyReq).execute().use { vResp ->
                        val vBody = vResp.body?.string() ?: ""
                        val idMatch = Regex(""""_applicant_job_id"\s*:\s*"${job.id}"""").find(vBody)
                        if (idMatch != null) {
                            val applicantIdMatch = Regex(""""id"\s*:\s*(\d+)""").find(vBody)
                            verifiedApplicantId = applicantIdMatch?.groupValues?.get(1)?.toLongOrNull()
                        }
                    }
                } catch (_: Exception) {}

                val finalMessage = if (verifiedApplicantId != null) {
                    "Your application was successfully saved in WordPress (Application ID: #$verifiedApplicantId) and linked to this job."
                } else {
                    serverMessage.ifBlank { "Your application was successfully submitted to the WordPress backend." }
                }

                Result.success(finalMessage)
            } else {
                Result.failure(Exception("Unable to submit application to WordPress backend. Please check your network connection and try again."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
