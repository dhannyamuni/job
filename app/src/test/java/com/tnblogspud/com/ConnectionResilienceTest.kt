package com.tnblogspud.com

import com.squareup.moshi.Types
import com.tnblogspud.com.data.api.BlogspudApiService
import com.tnblogspud.com.data.api.RetrofitClient
import com.tnblogspud.com.data.api.WordPressAuthInterceptor
import com.tnblogspud.com.data.api.WpCandidateResponse
import com.tnblogspud.com.data.api.WpEmployerResponse
import com.tnblogspud.com.data.api.WpJobResponse
import com.tnblogspud.com.data.api.WpParserUtils
import com.tnblogspud.com.data.api.WpRendered
import com.tnblogspud.com.data.api.WpSearchEmployerResult
import com.tnblogspud.com.data.api.WpSearchJobEmbedded
import com.tnblogspud.com.data.api.WpSearchJobResult
import com.tnblogspud.com.data.api.WpTerm
import com.tnblogspud.com.data.db.BookmarkDao
import com.tnblogspud.com.data.db.BookmarkEntity
import com.tnblogspud.com.data.repository.BlogspudRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response as RetrofitResponse
import java.util.Collections
import java.util.concurrent.TimeUnit

class ConnectionResilienceTest {

    private class FakeChain(
        private val initialRequest: Request,
        private val responder: (Request) -> Response
    ) : Interceptor.Chain {
        val observedRequests = mutableListOf<Request>()

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            observedRequests.add(request)
            return responder(request)
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 10_000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 10_000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 10_000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    private fun buildResponse(request: Request, code: Int, body: String = "[]"): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    @Test
    fun authInterceptor_hasNoHardcodedCredentialsByDefault() {
        val interceptor = WordPressAuthInterceptor()
        assertFalse("Default interceptor should not have hardcoded credentials", interceptor.hasCredentials())

        val req = Request.Builder()
            .url("https://blogspud.com/wp-json/wp/v2/job_listing?page=1&per_page=5")
            .build()
        val chain = FakeChain(req) { r -> buildResponse(r, 200) }

        val response = interceptor.intercept(chain)
        assertEquals(200, response.code)
        assertEquals(1, chain.observedRequests.size)
        assertNull("Public GET must not send Authorization header", chain.observedRequests[0].header("Authorization"))
        assertEquals(WordPressAuthInterceptor.DEFAULT_USER_AGENT, chain.observedRequests[0].header("User-Agent"))
    }

    @Test
    fun authInterceptor_clearsInvalidCredentialsAfter401Fallback() {
        val interceptor = WordPressAuthInterceptor()
        interceptor.updateCredentials("user@example.com", "invalid-app-pass")
        assertTrue(interceptor.hasCredentials())

        val req1 = Request.Builder()
            .url("https://blogspud.com/wp-json/wp/v2/job_listing?page=1")
            .build()
        val chain1 = FakeChain(req1) { r ->
            if (r.header("Authorization") != null) {
                buildResponse(r, 401, """{"code":"incorrect_password"}""")
            } else {
                buildResponse(r, 200, "[]")
            }
        }

        val resp1 = interceptor.intercept(chain1)
        assertEquals(200, resp1.code)
        assertEquals(2, chain1.observedRequests.size)
        assertNotNull(chain1.observedRequests[0].header("Authorization"))
        assertNull(chain1.observedRequests[1].header("Authorization"))
        assertFalse("Rejected credentials must be cleared after 401", interceptor.hasCredentials())

        // Subsequent request should go straight through without hitting 401 again
        val req2 = Request.Builder()
            .url("https://blogspud.com/wp-json/wp/v2/employer?page=1")
            .build()
        val chain2 = FakeChain(req2) { r -> buildResponse(r, 200, "[]") }

        val resp2 = interceptor.intercept(chain2)
        assertEquals(200, resp2.code)
        assertEquals(1, chain2.observedRequests.size)
        assertNull(chain2.observedRequests[0].header("Authorization"))
    }

    @Test
    fun moshi_handlesWordPressPhpEmptyArraysWithoutCrashing() {
        val moshi = RetrofitClient.createMoshi()
        val listType = Types.newParameterizedType(List::class.java, WpJobResponse::class.java)
        val adapter = moshi.adapter<List<WpJobResponse>>(listType)

        // WordPress / PHP frequently returns [] for empty associative arrays
        val trickyWpJson = """
            [
              {
                "id": 1001,
                "date": "2026-11-25T10:00:00",
                "slug": "senior-merchandiser",
                "link": "http://blogspud.com/job/senior-merchandiser/",
                "title": {"rendered": "Senior Merchandiser"},
                "content": {"rendered": "<p>Tiruppur garment export house</p>"},
                "meta": [],
                "metas": [],
                "_embedded": {
                  "wp:featuredmedia": [
                    {
                      "id": 55,
                      "source_url": "http://blogspud.com/wp-content/uploads/logo.png",
                      "media_details": []
                    }
                  ],
                  "wp:term": [[]]
                }
              },
              {
                "id": 1002,
                "date": "2026-11-25T11:00:00",
                "slug": "qc-supervisor",
                "link": "https://blogspud.com/job/qc-supervisor/",
                "title": {"rendered": "QC Supervisor"},
                "content": {"rendered": "<p>Checking & finishing QC</p>"},
                "meta": {"_job_salary": "25000"},
                "metas": {"_job_category": {"1055": "Finishing Qc"}},
                "_embedded": []
              }
            ]
        """.trimIndent()

        val parsed = adapter.fromJson(trickyWpJson)
        assertNotNull(parsed)
        assertEquals(2, parsed!!.size)
        assertEquals(1001L, parsed[0].id)
        assertTrue(parsed[0].meta?.isEmpty() == true)
        assertTrue(parsed[0].metas?.isEmpty() == true)
        assertNull(parsed[0].embedded?.featuredMedia?.firstOrNull()?.mediaDetails)
        assertEquals(
            "https://blogspud.com/wp-content/uploads/logo.png",
            WpParserUtils.extractFeaturedImageUrl(parsed[0].embedded)
        )
        assertEquals(1002L, parsed[1].id)
        assertNull(parsed[1].embedded)
    }

    @Test
    fun parserUtils_upgradesBlogspudHttpUrlsToHttps() {
        assertEquals(
            "https://blogspud.com/wp-content/uploads/image.jpg",
            WpParserUtils.normalizeHttpsUrl("http://blogspud.com/wp-content/uploads/image.jpg")
        )
        assertEquals(
            "https://www.blogspud.com/job/test/",
            WpParserUtils.normalizeHttpsUrl("http://www.blogspud.com/job/test/")
        )
        assertEquals(
            "https://blogspud.com/wp-content/uploads/logo.png",
            WpParserUtils.sanitizeImageUrl("http://blogspud.com/wp-content/uploads/logo.png")
        )
        assertEquals(
            "https://example.com/apply",
            WpParserUtils.normalizeHttpsUrl("https://example.com/apply")
        )
    }

    @Test
    fun moshi_parsesWpSearchJobResultWithEmbeddedSelfAndMetasMaps() {
        val moshi = RetrofitClient.createMoshi()
        val listType = Types.newParameterizedType(List::class.java, WpSearchJobResult::class.java)
        val adapter = moshi.adapter<List<WpSearchJobResult>>(listType)

        val liveSampleJson = """
            [
              {
                "id": 13380,
                "title": "Lot Incharge Jobs in Tiruppur",
                "url": "https://blogspud.com/job/lot-incharge-jobs-in-k-chettipalayam-tiruppur-1/",
                "type": "post",
                "subtype": "job_listing",
                "_embedded": {
                  "self": [
                    {
                      "id": 13380,
                      "date": "2026-11-26T07:53:50",
                      "slug": "lot-incharge-jobs-in-k-chettipalayam-tiruppur-1",
                      "link": "https://blogspud.com/job/lot-incharge-jobs-in-k-chettipalayam-tiruppur-1/",
                      "title": {"rendered": "Lot Incharge Jobs in Tiruppur"},
                      "metas": {
                        "_job_employer_name": "Prime Star Fashions",
                        "_job_salary": "",
                        "_job_phone": "9345813638",
                        "_job_experience": "Relevant experience",
                        "_job_expiry_date": "2026-12-26",
                        "_job_location": {"161": "India", "1083": "K. Chettipalayam", "162": "Tamil Nadu", "190": "Tiruppur"},
                        "_job_category": {"140": "Garments", "142": "Production"},
                        "_job_type": {"67": "Full Time"}
                      }
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val results = adapter.fromJson(liveSampleJson)
        assertNotNull(results)
        assertEquals(1, results!!.size)
        val embeddedSelf = results[0].embedded?.selfItems?.firstOrNull()
        assertNotNull(embeddedSelf)
        assertEquals(13380L, embeddedSelf!!.id)
        assertEquals("Prime Star Fashions", embeddedSelf.metas?.get("_job_employer_name"))
        assertEquals("9345813638", embeddedSelf.metas?.get("_job_phone"))
        val locMap = embeddedSelf.metas?.get("_job_location") as? Map<*, *>
        assertNotNull(locMap)
        assertEquals("Tiruppur", locMap!!["190"])
        assertEquals("K. Chettipalayam", locMap["1083"])
    }

    private class FakeBookmarkDao : BookmarkDao {
        override fun getAllBookmarks(): Flow<List<BookmarkEntity>> = flowOf(emptyList())
        override fun getBookmarksByType(type: String): Flow<List<BookmarkEntity>> = flowOf(emptyList())
        override fun isBookmarked(id: Long, itemType: String): Flow<Boolean> = flowOf(false)
        override suspend fun isBookmarkedDirect(id: Long, itemType: String): Boolean = false
        override suspend fun insertBookmark(bookmark: BookmarkEntity) {}
        override suspend fun deleteBookmark(id: Long, itemType: String) {}
    }

    private fun makeSearchJob(id: Long, locationId: Long = 190L, locationName: String = "Tiruppur"): WpSearchJobResult {
        val wpJob = WpJobResponse(
            id = id,
            date = "2026-11-26T07:53:50",
            slug = "job-$id",
            link = "https://blogspud.com/job/job-$id/",
            title = WpRendered("Garment Job #$id"),
            metas = mapOf(
                "_job_employer_name" to "Tiruppur Exports #$id",
                "_job_location" to mapOf(locationId.toString() to locationName),
                "_job_category" to mapOf("140" to "Garments"),
                "_job_type" to mapOf("67" to "Full Time")
            )
        )
        return WpSearchJobResult(
            id = id,
            title = "Garment Job #$id",
            url = "https://blogspud.com/job/job-$id/",
            embedded = WpSearchJobEmbedded(selfItems = listOf(wpJob))
        )
    }

    private class FakePaginatedApiService(
        private val pages: Map<Int, List<WpSearchJobResult>> = emptyMap(),
        private val totalCount: Int = 0,
        private val totalPages: Int = 1,
        private val jobCategoryPages: Map<Int, List<WpTerm>> = emptyMap(),
        private val jobCategoryTotalPages: Int = 1,
        private val wpCategoriesFallback: List<WpTerm> = emptyList()
    ) : BlogspudApiService {
        val requestedPages: MutableList<Int> = Collections.synchronizedList(mutableListOf())
        val requestedCategoryPages: MutableList<Int> = Collections.synchronizedList(mutableListOf())
        var wpFallbackCalled: Boolean = false

        override suspend fun searchJobListings(
            subtype: String,
            page: Int,
            perPage: Int,
            search: String?,
            embed: String,
            cacheControl: String?
        ): RetrofitResponse<List<WpSearchJobResult>> {
            requestedPages.add(page)
            val body = pages[page] ?: emptyList()
            val headers = Headers.headersOf(
                "X-WP-Total", totalCount.toString(),
                "X-WP-TotalPages", totalPages.toString()
            )
            return RetrofitResponse.success(body, headers)
        }

        override suspend fun getJobListings(
            page: Int,
            perPage: Int,
            search: String?,
            locationId: Long?,
            categoryId: Long?,
            jobTypeId: Long?,
            embed: String?,
            cacheControl: String?
        ): RetrofitResponse<List<WpJobResponse>> = RetrofitResponse.success(emptyList())

        override suspend fun getJobLocations(page: Int, perPage: Int, hideEmpty: Boolean, cacheControl: String?): RetrofitResponse<List<WpTerm>> =
            RetrofitResponse.success(emptyList())

        override suspend fun getJobCategories(page: Int, perPage: Int, hideEmpty: Boolean, cacheControl: String?): RetrofitResponse<List<WpTerm>> {
            requestedCategoryPages.add(page)
            val body = jobCategoryPages[page] ?: emptyList()
            val headers = Headers.headersOf("X-WP-TotalPages", jobCategoryTotalPages.toString())
            return RetrofitResponse.success(body, headers)
        }

        override suspend fun getWordPressCategories(page: Int, perPage: Int, hideEmpty: Boolean, cacheControl: String?): RetrofitResponse<List<WpTerm>> {
            wpFallbackCalled = true
            return RetrofitResponse.success(if (page == 1) wpCategoriesFallback else emptyList())
        }

        override suspend fun getJobTypes(page: Int, perPage: Int, hideEmpty: Boolean, cacheControl: String?): RetrofitResponse<List<WpTerm>> =
            RetrofitResponse.success(emptyList())

        override suspend fun getJobListingById(id: Long, embed: String, cacheControl: String?): RetrofitResponse<WpJobResponse> =
            RetrofitResponse.success(WpJobResponse(id = id))

        override suspend fun searchEmployers(
            subtype: String,
            page: Int,
            perPage: Int,
            search: String?,
            embed: String,
            cacheControl: String?
        ): RetrofitResponse<List<WpSearchEmployerResult>> = RetrofitResponse.success(emptyList())

        override suspend fun getEmployers(page: Int, perPage: Int, search: String?, embed: String?, cacheControl: String?): RetrofitResponse<List<WpEmployerResponse>> =
            RetrofitResponse.success(emptyList())

        override suspend fun getEmployerById(id: Long, embed: String, cacheControl: String?): RetrofitResponse<WpEmployerResponse> =
            RetrofitResponse.success(WpEmployerResponse(id = id))

        override suspend fun getCandidates(page: Int, perPage: Int, search: String?, embed: String?, cacheControl: String?): RetrofitResponse<List<WpCandidateResponse>> =
            RetrofitResponse.success(emptyList())

        override suspend fun getCandidateById(id: Long, embed: String, cacheControl: String?): RetrofitResponse<WpCandidateResponse> =
            RetrofitResponse.success(WpCandidateResponse(id = id))
    }

    @Test
    fun autoPagination_fetchesAllPagesAndDeduplicates338Jobs() = runBlocking {
        // Simulate 338 live vacancies split across 4 pages (100 + 100 + 100 + 38, plus 1 duplicate across page boundary)
        val page1 = (1L..100L).map { makeSearchJob(it) }
        val page2 = (101L..200L).map { makeSearchJob(it) }
        val page3 = (201L..300L).map { makeSearchJob(it) }
        val page4 = listOf(makeSearchJob(100L)) + (301L..338L).map { makeSearchJob(it) }

        val fakeApi = FakePaginatedApiService(
            pages = mapOf(1 to page1, 2 to page2, 3 to page3, 4 to page4),
            totalCount = 338,
            totalPages = 4
        )
        val repo = BlogspudRepository(fakeApi, FakeBookmarkDao())

        val emissions = repo.getJobListingsAutoPaginated().toList()
        assertTrue("Expected progressive multi-batch emissions", emissions.size >= 2)
        assertTrue(emissions.all { it.isSuccess })

        val first = emissions.first().getOrThrow()
        assertEquals(100, first.items.size)
        assertEquals(338, first.totalCount)
        assertEquals(4, first.totalPages)
        assertTrue("Page 1 should report more pages remaining", first.hasMore)

        val finalData = emissions.last().getOrThrow()
        assertEquals(338, finalData.items.size)
        assertEquals(338, finalData.totalCount)
        assertEquals(4, finalData.totalPages)
        assertFalse("Final emission should mark pagination complete", finalData.hasMore)
        assertEquals(listOf(1, 2, 3, 4), fakeApi.requestedPages.sorted())
    }

    @Test
    fun autoPagination_filtersAcrossAllPagesByTaxonomyId() = runBlocking {
        // Matching Tiruppur (190) jobs appear on every page 1..4 alongside non-matching Coimbatore (210) jobs
        val page1 = listOf(makeSearchJob(1L, 190L, "Tiruppur"), makeSearchJob(2L, 210L, "Coimbatore"))
        val page2 = listOf(makeSearchJob(3L, 210L, "Coimbatore"), makeSearchJob(4L, 190L, "Tiruppur"))
        val page3 = listOf(makeSearchJob(5L, 190L, "Tiruppur"))
        val page4 = listOf(makeSearchJob(6L, 210L, "Coimbatore"), makeSearchJob(7L, 190L, "Tiruppur"))

        val fakeApi = FakePaginatedApiService(
            pages = mapOf(1 to page1, 2 to page2, 3 to page3, 4 to page4),
            totalCount = 7,
            totalPages = 4
        )
        val repo = BlogspudRepository(fakeApi, FakeBookmarkDao())

        val emissions = repo.getJobListingsAutoPaginated(locationId = 190L).toList()
        val finalData = emissions.last().getOrThrow()

        assertEquals(listOf(1L, 4L, 5L, 7L), finalData.items.map { it.id })
        assertEquals(4, finalData.totalCount)
        assertFalse(finalData.hasMore)
        assertEquals(listOf(1, 2, 3, 4), fakeApi.requestedPages.sorted())
    }

    @Test
    fun jobFilterMatcher_searchesByTitleKeywordsAndWordPressCategories() {
        val jobs = listOf(
            com.tnblogspud.com.data.api.JobListing(
                id = 1L,
                title = "Senior Merchandiser",
                companyName = "Prime Star Fashions",
                location = "Tiruppur",
                jobType = "Full Time",
                category = "Garments",
                skills = "Costing, Buyer Coordination",
                categoryIds = setOf(140L),
                jobTypeIds = setOf(67L),
                locationIds = setOf(190L)
            ),
            com.tnblogspud.com.data.api.JobListing(
                id = 2L,
                title = "Graphic Design Intern",
                companyName = "Textile Media Studio",
                location = "Remote / Work From Home",
                jobType = "Internship",
                category = "Design",
                skills = "Photoshop, Illustrator",
                categoryIds = setOf(205L),
                jobTypeIds = setOf(71L),
                locationIds = setOf(162L)
            ),
            com.tnblogspud.com.data.api.JobListing(
                id = 3L,
                title = "Cutting Incharge",
                companyName = "Knitwear Exports",
                location = "Coimbatore",
                jobType = "Full Time",
                category = "Production",
                skills = "Fabric Laying, Pattern",
                categoryIds = setOf(142L),
                jobTypeIds = setOf(67L),
                locationIds = setOf(183L)
            )
        )

        // Title search
        val byTitle = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(jobs, searchQuery = "merchandiser")
        assertEquals(listOf(1L), byTitle.map { it.id })

        // Multi-keyword search spanning title + location + skill
        val byMultiKeyword = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(jobs, searchQuery = "cutting pattern coimbatore")
        assertEquals(listOf(3L), byMultiKeyword.map { it.id })

        // WordPress Job Type filter with hyphen/space normalization ("Full-time" matches "Full Time")
        val fullTimeFilter = com.tnblogspud.com.data.api.JobFilterItem(id = 67L, name = "Full-time", slug = "full-time")
        val byFullTime = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(jobs, selectedJobType = fullTimeFilter)
        assertEquals(listOf(1L, 3L), byFullTime.map { it.id })

        // Remote work filter
        val remoteFilter = com.tnblogspud.com.data.api.JobFilterItem(id = 0L, name = "Remote", slug = "remote")
        val byRemote = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(jobs, selectedJobType = remoteFilter)
        assertEquals(listOf(2L), byRemote.map { it.id })

        // Internship filter
        val internFilter = com.tnblogspud.com.data.api.JobFilterItem(id = 71L, name = "Internship", slug = "internship")
        val byIntern = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(jobs, selectedJobType = internFilter)
        assertEquals(listOf(2L), byIntern.map { it.id })

        // Combined WordPress category ID + keyword search
        val garmentsCat = com.tnblogspud.com.data.api.JobFilterItem(id = 140L, name = "Garments", slug = "garments")
        val combined = com.tnblogspud.com.ui.JobFilterMatcher.filterJobs(
            jobs = jobs,
            searchQuery = "costing",
            selectedCategory = garmentsCat,
            selectedJobType = fullTimeFilter
        )
        assertEquals(listOf(1L), combined.map { it.id })
    }

    @Test
    fun repository_fetchesPaginatedWordPressCategoriesAndFallback() = runBlocking {
        // Multi-page job_listing_category fetch
        val apiMultiPage = FakePaginatedApiService(
            jobCategoryPages = mapOf(
                1 to listOf(WpTerm(140L, "Garments", "garments", "job_listing_category", 145)),
                2 to listOf(WpTerm(142L, "Production", "production", "job_listing_category", 42))
            ),
            jobCategoryTotalPages = 2
        )
        val repo1 = BlogspudRepository(apiMultiPage, FakeBookmarkDao())
        val categories1 = repo1.getJobCategories().getOrThrow()
        assertEquals(listOf(1, 2), apiMultiPage.requestedCategoryPages)
        assertEquals(listOf(140L, 142L), categories1.map { it.id })
        assertFalse(apiMultiPage.wpFallbackCalled)

        // Fallback to standard wp/v2/categories when job_listing_category is empty
        val apiFallback = FakePaginatedApiService(
            jobCategoryPages = mapOf(1 to emptyList()),
            wpCategoriesFallback = listOf(WpTerm(12L, "Remote Jobs", "remote-jobs", "category", 18))
        )
        val repo2 = BlogspudRepository(apiFallback, FakeBookmarkDao())
        val categories2 = repo2.getJobCategories().getOrThrow()
        assertTrue(apiFallback.wpFallbackCalled)
        assertEquals(listOf("Remote Jobs"), categories2.map { it.name })
    }

    @Test
    fun repository_prefersSpecificCategoryAndDoesNotFabricateFullTime() {
        val repo = BlogspudRepository(FakePaginatedApiService(), FakeBookmarkDao())
        val wpJob = WpJobResponse(
            id = 999L,
            date = "2026-12-25T08:00:00",
            slug = "pattern-master-job",
            title = WpRendered("Pattern Master &amp; CAD"),
            content = WpRendered("<p>Immediate opening for pattern master</p>"),
            metas = mapOf(
                "_job_location" to mapOf("161" to "India", "162" to "Tamil Nadu", "190" to "Tiruppur"),
                "_job_category" to mapOf("140" to "Garments", "149" to "Pattern Making &amp; CAD", "285" to "Pattern Master"),
                "_job_type" to emptyList<String>()
            )
        )

        val mapped = repo.mapJob(wpJob)
        assertEquals("Pattern Master & CAD", mapped.title)
        assertEquals("Pattern Making & CAD", mapped.category)
        assertTrue("Umbrella category Garments must remain in categories list for filtering", mapped.categories.contains("Garments"))
        assertTrue("Garments ID 140 must remain in categoryIds", mapped.categoryIds.contains(140L))
        assertEquals("Untyped job must not be falsely labeled Full Time", "", mapped.jobType)
        assertTrue("Untyped job must not have fabricated jobTypes", mapped.jobTypes.isEmpty())
        assertTrue("Excerpt must be populated from content", mapped.excerpt.contains("pattern master", ignoreCase = true))
    }

    @Test
    fun repository_filtersOutNoisyAndZeroCountTaxonomyTerms() = runBlocking {
        val api = FakePaginatedApiService(
            jobCategoryPages = mapOf(
                1 to listOf(
                    WpTerm(140L, "Garments", "garments", "job_listing_category", 1359),
                    WpTerm(160L, "HR &amp; Administration", "hr-admin", "job_listing_category", 172),
                    WpTerm(900L, "255", "255", "job_listing_category", 4),
                    WpTerm(901L, "— Staff Wanted —", "staff-wanted", "job_listing_category", 2),
                    WpTerm(902L, "*Freshers - 4 Nos*", "freshers", "job_listing_category", 1),
                    WpTerm(903L, "Empty Category", "empty-cat", "job_listing_category", 0)
                )
            ),
            jobCategoryTotalPages = 1
        )
        val repo = BlogspudRepository(api, FakeBookmarkDao())
        val categories = repo.getJobCategories().getOrThrow()

        assertEquals(listOf("Garments", "HR & Administration"), categories.map { it.name })
    }

    @Test
    fun autoPagination_prefersJobListingEndpointWithFullContentOverSearch() = runBlocking {
        val fullJob = WpJobResponse(
            id = 5001L,
            date = "2026-12-25T09:00:00",
            slug = "qc-inspector",
            title = WpRendered("QC Inspector"),
            content = WpRendered("<p>Full garment inspection description available</p>"),
            metas = mapOf(
                "_job_location" to mapOf("190" to "Tiruppur"),
                "_job_category" to mapOf("140" to "Garments", "143" to "Quality Control")
            )
        )
        val baseFake = FakePaginatedApiService(
            pages = mapOf(1 to listOf(makeSearchJob(5001L))),
            totalCount = 1,
            totalPages = 1
        )
        var observedEmbedParam: String? = "UNSET"
        val primaryApi = object : BlogspudApiService by baseFake {
            override suspend fun getJobListings(
                page: Int,
                perPage: Int,
                search: String?,
                locationId: Long?,
                categoryId: Long?,
                jobTypeId: Long?,
                embed: String?,
                cacheControl: String?
            ): RetrofitResponse<List<WpJobResponse>> {
                observedEmbedParam = embed
                val headers = Headers.headersOf("X-WP-Total", "1", "X-WP-TotalPages", "1")
                return RetrofitResponse.success(listOf(fullJob), headers)
            }
        }
        val repo = BlogspudRepository(primaryApi, FakeBookmarkDao())
        val emissions = repo.getJobListingsAutoPaginated().toList()
        val job = emissions.last().getOrThrow().items.single()

        assertNull("List endpoint should omit _embed to avoid slow payloads", observedEmbedParam)
        assertEquals(5001L, job.id)
        assertEquals("Quality Control", job.category)
        assertTrue(job.contentHtml.contains("Full garment inspection"))
        assertTrue(job.excerpt.contains("Full garment inspection"))
    }

    @Test
    fun mapJob_decodesMetaHtmlEntitiesAndNormalizesPlaceholderEmployerCtas() {
        val repo = BlogspudRepository(FakePaginatedApiService(), FakeBookmarkDao())
        val jobWithCta = WpJobResponse(
            id = 16451L,
            title = WpRendered("Tailor Wanted"),
            metas = mapOf(
                "_job_employer_name" to "Join Our Team!",
                "_job_qualification" to "10th &amp; Diploma",
                "_job_experience" to "2&#8211;3 Years",
                "_job_skills" to "Overlock &amp; Flatlock",
                "_job_address" to "Avinashi &amp; Tiruppur"
            )
        )
        val mappedCta = repo.mapJob(jobWithCta)
        assertEquals("Direct Employer", mappedCta.companyName)
        assertEquals("10th & Diploma", mappedCta.qualification)
        assertEquals("2–3 Years", mappedCta.experience)
        assertEquals("Overlock & Flatlock", mappedCta.skills)
        assertEquals("Avinashi & Tiruppur", mappedCta.location)

        val jobWithEntityCompany = WpJobResponse(
            id = 16452L,
            title = WpRendered("Merchandiser"),
            metas = mapOf("_job_employer_name" to "A &amp; B Garments")
        )
        assertEquals("A & B Garments", repo.mapJob(jobWithEntityCompany).companyName)

        val jobWithWeAreHiring = WpJobResponse(
            id = 16453L,
            title = WpRendered("QC Checker"),
            metas = mapOf("_job_employer_name" to "We Are Hiring")
        )
        assertEquals("Direct Employer", repo.mapJob(jobWithWeAreHiring).companyName)
    }
}


