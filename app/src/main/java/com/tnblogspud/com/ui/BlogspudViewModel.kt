package com.tnblogspud.com.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tnblogspud.com.data.api.Candidate
import com.tnblogspud.com.data.api.Employer
import com.tnblogspud.com.data.api.JobFilterItem
import com.tnblogspud.com.data.api.JobFilterCriteria
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.data.api.RetrofitClient
import com.tnblogspud.com.data.db.AppDatabase
import com.tnblogspud.com.data.db.BookmarkEntity
import com.tnblogspud.com.data.db.NotificationEntity
import com.tnblogspud.com.data.repository.BlogspudRepository
import com.tnblogspud.com.service.BlogspudFirebaseMessagingService
import com.tnblogspud.com.util.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

object JobFilterMatcher {
    private fun normalizeToken(value: String): String {
        return value.lowercase()
            .replace('-', ' ')
            .replace('_', ' ')
            .replace('/', ' ')
            .replace('&', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun textMatchesLabel(candidate: String, target: String, targetSlug: String = ""): Boolean {
        if (candidate.isBlank()) return false
        val normCandidate = normalizeToken(candidate)
        val normTarget = normalizeToken(target)
        val normSlug = normalizeToken(targetSlug)
        if (normTarget.isNotBlank() && (normCandidate.contains(normTarget) || normTarget.contains(normCandidate))) {
            return true
        }
        if (normSlug.isNotBlank() && (normCandidate.contains(normSlug) || normSlug.contains(normCandidate))) {
            return true
        }
        return false
    }

    fun filterJobs(
        jobs: List<JobListing>,
        searchQuery: String = "",
        selectedLocation: JobFilterItem? = null,
        selectedCategory: JobFilterItem? = null,
        selectedJobType: JobFilterItem? = null
    ): List<JobListing> {
        val cleanQuery = searchQuery.trim()
        if (cleanQuery.isBlank() && selectedLocation == null && selectedCategory == null && selectedJobType == null) {
            return jobs
        }

        val queryTokens = cleanQuery
            .split(Regex("\\s+"))
            .map { normalizeToken(it) }
            .filter { it.isNotBlank() }

        return jobs.filter { job ->
            val matchesLocation = selectedLocation == null ||
                (selectedLocation.id > 0 && job.locationIds.contains(selectedLocation.id)) ||
                textMatchesLabel(job.location, selectedLocation.name, selectedLocation.slug) ||
                job.locations.any { textMatchesLabel(it, selectedLocation.name, selectedLocation.slug) }

            val matchesCategory = selectedCategory == null ||
                (selectedCategory.id > 0 && job.categoryIds.contains(selectedCategory.id)) ||
                textMatchesLabel(job.category, selectedCategory.name, selectedCategory.slug) ||
                textMatchesLabel(job.industry, selectedCategory.name, selectedCategory.slug) ||
                job.categories.any { textMatchesLabel(it, selectedCategory.name, selectedCategory.slug) }

            val matchesJobType = if (selectedJobType == null) {
                true
            } else {
                val isRemoteFilter = normalizeToken(selectedJobType.name).contains("remote") ||
                    normalizeToken(selectedJobType.slug).contains("remote")
                (selectedJobType.id > 0 && job.jobTypeIds.contains(selectedJobType.id)) ||
                    textMatchesLabel(job.jobType, selectedJobType.name, selectedJobType.slug) ||
                    job.jobTypes.any { textMatchesLabel(it, selectedJobType.name, selectedJobType.slug) } ||
                    (isRemoteFilter && (
                        job.title.contains("remote", ignoreCase = true) ||
                            job.title.contains("work from home", ignoreCase = true) ||
                            job.location.contains("remote", ignoreCase = true) ||
                            job.location.contains("work from home", ignoreCase = true) ||
                            job.excerpt.contains("remote", ignoreCase = true) ||
                            job.excerpt.contains("work from home", ignoreCase = true) ||
                            job.categories.any { it.contains("remote", ignoreCase = true) }
                        ))
            }

            val matchesSearch = if (queryTokens.isEmpty()) {
                true
            } else {
                val searchableText = normalizeToken(
                    buildString {
                        append(job.title).append(' ')
                        append(job.companyName).append(' ')
                        append(job.location).append(' ')
                        append(job.locations.joinToString(" ")).append(' ')
                        append(job.category).append(' ')
                        append(job.industry).append(' ')
                        append(job.categories.joinToString(" ")).append(' ')
                        append(job.jobType).append(' ')
                        append(job.jobTypes.joinToString(" ")).append(' ')
                        append(job.skills).append(' ')
                        append(job.experience).append(' ')
                        append(job.qualification).append(' ')
                        append(job.excerpt)
                    }
                )
                queryTokens.all { token -> searchableText.contains(token) }
            }

            matchesLocation && matchesCategory && matchesJobType && matchesSearch
        }
    }
}

data class JobsUiState(
    val jobs: List<JobListing> = emptyList(),
    val homeRecommendedJobs: List<JobListing> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    // Multi-factor filter criteria (WordPress taxonomy items)
    val selectedLocation: JobFilterItem? = null,
    val selectedIndustry: JobFilterItem? = null,
    val selectedJobType: JobFilterItem? = null,
    // Available filter options fetched from WordPress REST API taxonomy endpoints
    val availableLocations: List<JobFilterItem> = emptyList(),
    val availableIndustries: List<JobFilterItem> = emptyList(),
    val availableJobTypes: List<JobFilterItem> = emptyList(),
    val isLoadingFilters: Boolean = false,
    val isFilterSheetVisible: Boolean = false,
    val activeFilterTab: Int = 0, // 0 = Location, 1 = Categories, 2 = Job Type
    // Legacy single category string support (synced dynamically with WordPress categories)
    val selectedCategory: String = "",
    val categories: List<String> = listOf("All"),
    val currentPage: Int = 1,
    val hasMorePages: Boolean = true,
    val totalCount: Int = 0,
    val totalPages: Int = 0
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedLocation != null) count++
            if (selectedIndustry != null) count++
            if (selectedJobType != null) count++
            return count
        }

    val hasActiveFilters: Boolean
        get() = activeFilterCount > 0

    val hasSearchOrFilters: Boolean
        get() = hasActiveFilters || searchQuery.isNotBlank()

    // Instantaneous filtering across all retrieved WordPress jobs by title, keywords, and taxonomy filters
    val displayJobs: List<JobListing>
        get() = JobFilterMatcher.filterJobs(
            jobs = jobs,
            searchQuery = searchQuery,
            selectedLocation = selectedLocation,
            selectedCategory = selectedIndustry,
            selectedJobType = selectedJobType
        )
}

data class EmployersUiState(
    val employers: List<Employer> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val currentPage: Int = 1,
    val hasMorePages: Boolean = true,
    val totalCount: Int = 0,
    val totalPages: Int = 0
)

data class CandidatesUiState(
    val candidates: List<Candidate> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val currentPage: Int = 1,
    val hasMorePages: Boolean = true,
    val totalCount: Int = 0,
    val totalPages: Int = 0
)

data class UserAccount(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "Candidate", // "Candidate" or "Employer"
    val experience: String = "",
    val companyName: String = "",
    val designation: String = "",
    val skills: String = "",
    val isLoggedIn: Boolean = false
)

data class JobNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val isRead: Boolean = false,
    val category: String = "Alert", // "Alert", "Application", "WhatsApp", "Employer", "General"
    val relatedJobId: Long? = null,
    val rawTimestamp: Long = System.currentTimeMillis(),
    val location: String? = null,
    val companyName: String? = null
)

data class SettingsState(
    val pushNotificationsEnabled: Boolean = true,
    val newJobAlertsEnabled: Boolean = true,
    val applicationStatusAlertsEnabled: Boolean = true,
    val employerAlertsEnabled: Boolean = true,
    val generalAnnouncementsEnabled: Boolean = true,
    val whatsappJobAlertsEnabled: Boolean = true,
    val dailyJobDigest: Boolean = true,
    val preferredLocations: Set<String> = emptySet(),
    val preferredCategories: Set<String> = emptySet(),
    val fcmToken: String = "",
    val preferredCurrency: String = "INR (₹)",
    val dataSaver: Boolean = false
)

data class ApplicantProfile(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val experience: String = "",
    val resumeUrl: String = ""
)

data class JobApplicationState(
    val isSubmitting: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val submittedJobId: Long? = null
)

class BlogspudViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val bookmarkDao = db.bookmarkDao()
    private val notificationDao = db.notificationDao()

    private val repository = BlogspudRepository(
        apiService = RetrofitClient.apiService,
        bookmarkDao = bookmarkDao
    )

    private val prefs: SharedPreferences =
        application.getSharedPreferences("blogspud_prefs", Context.MODE_PRIVATE)

    // 1. Jobs State
    private val _jobsState = MutableStateFlow(JobsUiState())
    val jobsState: StateFlow<JobsUiState> = _jobsState.asStateFlow()

    // 2. Employers State
    private val _employersState = MutableStateFlow(EmployersUiState())
    val employersState: StateFlow<EmployersUiState> = _employersState.asStateFlow()

    // 3. Candidates State
    private val _candidatesState = MutableStateFlow(CandidatesUiState())
    val candidatesState: StateFlow<CandidatesUiState> = _candidatesState.asStateFlow()

    // 4. Saved Bookmarks
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarksFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 5. Light/Dark Theme State Preference (null = follows system by default, true = Dark, false = Light)
    private val _isDarkTheme = MutableStateFlow<Boolean?>(
        if (prefs.contains("pref_is_dark_theme")) {
            prefs.getBoolean("pref_is_dark_theme", true)
        } else {
            null
        }
    )
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    fun toggleDarkTheme(currentEffectiveDark: Boolean) {
        val newTheme = !currentEffectiveDark
        _isDarkTheme.value = newTheme
        prefs.edit().putBoolean("pref_is_dark_theme", newTheme).apply()
    }

    // Default seeded notifications
    private val defaultNotifications = listOf(
        JobNotification(
            id = "notif_1",
            title = "📢 New Merchandiser Job Posted",
            message = "A leading textile exporter in Tiruppur is looking for a Senior Merchandiser (Salary: ₹35,000 - ₹50,000).",
            timestamp = "10 mins ago",
            isRead = false,
            category = "JobAlert",
            location = "Tiruppur",
            companyName = "Tiruppur Export Garments",
            relatedJobId = null
        ),
        JobNotification(
            id = "notif_2",
            title = "Quality Control / QC Manager Opening",
            message = "New vacancy for Garment QC Manager in Coimbatore. Apply directly or connect via HR WhatsApp.",
            timestamp = "2 hours ago",
            isRead = false,
            category = "JobAlert",
            location = "Coimbatore",
            companyName = "Apex Textile Mills",
            relatedJobId = null
        ),
        JobNotification(
            id = "notif_3",
            title = "Application Status: Forwarded",
            message = "Your job application has been successfully forwarded to the employer via BlogSpud portal.",
            timestamp = "1 day ago",
            isRead = true,
            category = "Application"
        ),
        JobNotification(
            id = "notif_4",
            title = "WhatsApp Job Alerts Activated",
            message = "You are subscribed to instant WhatsApp job updates for new textile & garment vacancies.",
            timestamp = "3 days ago",
            isRead = true,
            category = "WhatsApp"
        )
    )

    // Reactive notifications flow from Room database
    val notifications: StateFlow<List<JobNotification>> = notificationDao.getAllNotifications()
        .map { entities ->
            entities.map { entity ->
                JobNotification(
                    id = entity.id,
                    title = entity.title,
                    message = entity.message,
                    timestamp = if (entity.formattedTime.isNotBlank()) entity.formattedTime else NotificationHelper.formatRelativeTime(entity.timestamp),
                    isRead = entity.isRead,
                    category = entity.category,
                    relatedJobId = entity.relatedJobId,
                    rawTimestamp = entity.timestamp,
                    location = entity.location,
                    companyName = entity.companyName
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = defaultNotifications
        )

    // Settings State
    private val _settingsState = MutableStateFlow(
        SettingsState(
            pushNotificationsEnabled = prefs.getBoolean("pref_push_notifs", true),
            newJobAlertsEnabled = prefs.getBoolean("pref_notif_new_jobs", true),
            applicationStatusAlertsEnabled = prefs.getBoolean("pref_notif_applications", true),
            employerAlertsEnabled = prefs.getBoolean("pref_notif_employer", true),
            generalAnnouncementsEnabled = prefs.getBoolean("pref_notif_announcements", true),
            whatsappJobAlertsEnabled = prefs.getBoolean("pref_whatsapp_alerts", true),
            dailyJobDigest = prefs.getBoolean("pref_daily_digest", true),
            preferredLocations = prefs.getStringSet("pref_preferred_locations", setOf("Tiruppur", "Coimbatore")) ?: setOf("Tiruppur", "Coimbatore"),
            preferredCategories = prefs.getStringSet("pref_preferred_categories", setOf("Merchandiser", "Quality / QC")) ?: setOf("Merchandiser", "Quality / QC"),
            fcmToken = prefs.getString("pref_fcm_token", "") ?: "",
            preferredCurrency = "INR (₹)",
            dataSaver = prefs.getBoolean("pref_data_saver", false)
        )
    )
    val settingsState: StateFlow<SettingsState> = _settingsState.asStateFlow()

    private var jobsFetchJob: Job? = null
    private var jobDebounceJob: Job? = null

    private var employersFetchJob: Job? = null
    private var employerDebounceJob: Job? = null

    private var candidatesFetchJob: Job? = null
    private var candidateDebounceJob: Job? = null

    init {
        // Fast start: only request initial jobs feed. Employers & Candidates are loaded on demand.
        loadJobs(refresh = false)
        loadFilterOptions()
        seedInitialNotificationsIfEmpty()
    }

    /**
     * Loads WordPress REST API taxonomy filter options (locations, categories, job types)
     */
    fun loadFilterOptions() {
        viewModelScope.launch {
            _jobsState.value = _jobsState.value.copy(isLoadingFilters = true)
            // Slight stagger so the initial Home/Jobs listing request completes without socket contention
            delay(150)
            val locationsResult = repository.getJobLocations()
            val categoriesResult = repository.getJobCategories()
            val typesResult = repository.getJobTypes()

            val locations = locationsResult.getOrDefault(emptyList())
            val categories = categoriesResult.getOrDefault(emptyList())
            val types = typesResult.getOrDefault(emptyList())

            val quickCategoryLabels = listOf("All") + categories.take(15).map { it.name }

            _jobsState.value = _jobsState.value.copy(
                availableLocations = locations,
                availableIndustries = categories,
                availableJobTypes = types,
                categories = quickCategoryLabels,
                isLoadingFilters = false
            )
        }
    }

    /**
     * Lazily loads employers when the Employers tab is viewed, avoiding heavy startup network contention.
     */
    fun ensureEmployersLoaded() {
        if (_employersState.value.employers.isEmpty() && !_employersState.value.isLoading) {
            loadEmployers(refresh = false)
        }
    }

    /**
     * Lazily loads candidates when the Candidates tab is viewed, avoiding heavy startup network contention.
     */
    fun ensureCandidatesLoaded() {
        if (_candidatesState.value.candidates.isEmpty() && !_candidatesState.value.isLoading) {
            loadCandidates(refresh = false)
        }
    }

    // ==========================================
    // 1. JOBS LOGIC
    // ==========================================

    fun loadJobs(refresh: Boolean = false) {
        val currentState = _jobsState.value
        val shouldStartFullAutoPagination = refresh || currentState.jobs.isEmpty()

        if (shouldStartFullAutoPagination) {
            jobsFetchJob?.cancel()
            _jobsState.value = currentState.copy(
                isRefreshing = refresh,
                isLoading = currentState.jobs.isEmpty(),
                isLoadingMore = false,
                errorMessage = null,
                currentPage = 1,
                hasMorePages = true
            )
        } else {
            // If automatic pagination is already in progress or all pages are loaded, avoid duplicate requests
            if (currentState.isLoading || currentState.isLoadingMore || currentState.isRefreshing || !currentState.hasMorePages) {
                return
            }
            _jobsState.value = currentState.copy(isLoadingMore = true, errorMessage = null)
        }

        if (shouldStartFullAutoPagination) {
            // Always auto-paginate the complete WordPress job catalog (338+ live jobs) so search
            // and category/job-type/location filters operate instantaneously across every listing.
            jobsFetchJob = viewModelScope.launch {
                repository.getJobListingsAutoPaginated(
                    searchQuery = null,
                    locationId = null,
                    categoryId = null,
                    jobTypeId = null,
                    forceRefresh = refresh
                ).collect { result ->
                    result.onSuccess { paginatedData ->
                        val updatedList = paginatedData.items.distinctBy { it.id }

                        _jobsState.value = _jobsState.value.copy(
                            jobs = updatedList,
                            homeRecommendedJobs = if (updatedList.isNotEmpty()) updatedList else _jobsState.value.homeRecommendedJobs,
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = paginatedData.hasMore,
                            errorMessage = null,
                            currentPage = paginatedData.page + 1,
                            hasMorePages = paginatedData.hasMore,
                            totalCount = maxOf(paginatedData.totalCount, updatedList.size),
                            totalPages = paginatedData.totalPages
                        )
                    }.onFailure { error ->
                        _jobsState.value = _jobsState.value.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = if (_jobsState.value.jobs.isEmpty()) {
                                formatErrorMessage(error, "jobs")
                            } else {
                                null
                            },
                            hasMorePages = _jobsState.value.jobs.isEmpty()
                        )
                    }
                }
            }
        } else {
            // Fallback incremental page fetch if manual resume is ever triggered
            val pageToFetch = _jobsState.value.currentPage
            jobsFetchJob = viewModelScope.launch {
                val result = repository.getJobListings(
                    page = pageToFetch,
                    perPage = 100,
                    searchQuery = null,
                    locationId = null,
                    categoryId = null,
                    jobTypeId = null,
                    forceRefresh = false
                )

                result.onSuccess { paginatedData ->
                    val updatedList = (_jobsState.value.jobs + paginatedData.items).distinctBy { it.id }
                    _jobsState.value = _jobsState.value.copy(
                        jobs = updatedList,
                        homeRecommendedJobs = if (updatedList.isNotEmpty()) updatedList else _jobsState.value.homeRecommendedJobs,
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = null,
                        currentPage = pageToFetch + 1,
                        hasMorePages = paginatedData.hasMore,
                        totalCount = maxOf(paginatedData.totalCount, updatedList.size),
                        totalPages = paginatedData.totalPages
                    )
                }.onFailure { error ->
                    _jobsState.value = _jobsState.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = if (_jobsState.value.jobs.isEmpty()) {
                            formatErrorMessage(error, "jobs")
                        } else {
                            null
                        },
                        hasMorePages = false
                    )
                }
            }
        }
    }

    private fun ensureCatalogLoaded() {
        val state = _jobsState.value
        if (state.jobs.isEmpty() && !state.isLoading && !state.isRefreshing) {
            loadJobs(refresh = false)
        }
    }

    fun onJobSearchChanged(query: String) {
        jobDebounceJob?.cancel()
        _jobsState.value = _jobsState.value.copy(searchQuery = query)
        ensureCatalogLoaded()
    }

    fun onJobSearchTriggered() {
        jobDebounceJob?.cancel()
        ensureCatalogLoaded()
    }

    fun onJobCategorySelected(category: String) {
        val isDeselecting = category.equals("All", ignoreCase = true) ||
            category.equals("All Categories", ignoreCase = true) ||
            _jobsState.value.selectedCategory.equals(category, ignoreCase = true)
        val newCategory = if (isDeselecting) "" else category
        val matchedIndustry = if (newCategory.isNotBlank()) {
            _jobsState.value.availableIndustries.firstOrNull { it.name.equals(newCategory, ignoreCase = true) }
                ?: JobFilterItem(id = 0, name = newCategory)
        } else {
            null
        }

        _jobsState.value = _jobsState.value.copy(
            selectedCategory = newCategory,
            selectedIndustry = matchedIndustry
        )
        jobDebounceJob?.cancel()
        ensureCatalogLoaded()
    }

    // ==========================================
    // MULTI-FACTOR FILTER HANDLERS (Location, Category, Job Type)
    // ==========================================

    fun showFilterSheet(initialTab: Int = 0) {
        _jobsState.value = _jobsState.value.copy(
            isFilterSheetVisible = true,
            activeFilterTab = initialTab
        )
        if (_jobsState.value.availableLocations.isEmpty() || _jobsState.value.availableIndustries.isEmpty()) {
            loadFilterOptions()
        }
    }

    fun dismissFilterSheet() {
        _jobsState.value = _jobsState.value.copy(isFilterSheetVisible = false)
    }

    fun setFilterTab(tab: Int) {
        _jobsState.value = _jobsState.value.copy(activeFilterTab = tab)
    }

    fun selectLocationFilter(location: JobFilterItem?) {
        val current = _jobsState.value.selectedLocation
        val newSelection = if (location != null && current?.id == location.id && current.name.equals(location.name, ignoreCase = true)) {
            null
        } else {
            location
        }
        _jobsState.value = _jobsState.value.copy(selectedLocation = newSelection)
        ensureCatalogLoaded()
    }

    fun selectIndustryFilter(industry: JobFilterItem?) {
        val current = _jobsState.value.selectedIndustry
        val newSelection = if (industry != null && current?.id == industry.id && current.name.equals(industry.name, ignoreCase = true)) {
            null
        } else {
            industry
        }
        _jobsState.value = _jobsState.value.copy(
            selectedIndustry = newSelection,
            selectedCategory = newSelection?.name ?: ""
        )
        ensureCatalogLoaded()
    }

    fun selectJobTypeFilter(jobType: JobFilterItem?) {
        val current = _jobsState.value.selectedJobType
        val newSelection = if (jobType != null && current?.id == jobType.id && current.name.equals(jobType.name, ignoreCase = true)) {
            null
        } else {
            jobType
        }
        _jobsState.value = _jobsState.value.copy(selectedJobType = newSelection)
        ensureCatalogLoaded()
    }

    fun applyFilters(
        location: JobFilterItem?,
        industry: JobFilterItem?,
        jobType: JobFilterItem?
    ) {
        _jobsState.value = _jobsState.value.copy(
            selectedLocation = location,
            selectedIndustry = industry,
            selectedJobType = jobType,
            selectedCategory = industry?.name ?: "",
            isFilterSheetVisible = false
        )
        ensureCatalogLoaded()
    }

    fun clearAllFilters() {
        _jobsState.value = _jobsState.value.copy(
            selectedLocation = null,
            selectedIndustry = null,
            selectedJobType = null,
            selectedCategory = "",
            searchQuery = ""
        )
        ensureCatalogLoaded()
    }

    fun clearLocationFilter() {
        _jobsState.value = _jobsState.value.copy(selectedLocation = null)
        ensureCatalogLoaded()
    }

    fun clearIndustryFilter() {
        _jobsState.value = _jobsState.value.copy(
            selectedIndustry = null,
            selectedCategory = ""
        )
        ensureCatalogLoaded()
    }

    fun clearJobTypeFilter() {
        _jobsState.value = _jobsState.value.copy(selectedJobType = null)
        ensureCatalogLoaded()
    }

    fun toggleJobBookmark(job: JobListing) {
        viewModelScope.launch {
            val isCurrentlyBookmarked = repository.isBookmarked(job.id, "JOB")
            if (isCurrentlyBookmarked) {
                repository.removeBookmark(job.id, "JOB")
            } else {
                repository.saveJobBookmark(job)
            }
        }
    }

    fun getJobById(id: Long): JobListing? {
        return _jobsState.value.jobs.find { it.id == id }
            ?: _jobsState.value.homeRecommendedJobs.find { it.id == id }
            ?: repository.getCachedJobById(id)
    }

    fun fetchJobById(id: Long, onResult: (JobListing?) -> Unit) {
        viewModelScope.launch {
            val result = repository.getJobById(id)
            onResult(result.getOrNull())
        }
    }

    // ==========================================
    // 2. EMPLOYERS LOGIC
    // ==========================================

    fun loadEmployers(refresh: Boolean = false) {
        val currentState = _employersState.value
        if (refresh) {
            employersFetchJob?.cancel()
            _employersState.value = currentState.copy(
                isRefreshing = true,
                isLoading = currentState.employers.isEmpty(),
                errorMessage = null,
                currentPage = 1,
                hasMorePages = true
            )
        } else {
            if (currentState.isLoading || currentState.isLoadingMore || currentState.isRefreshing || !currentState.hasMorePages) {
                return
            }
            if (currentState.employers.isEmpty()) {
                _employersState.value = currentState.copy(isLoading = true, errorMessage = null)
            } else {
                _employersState.value = currentState.copy(isLoadingMore = true, errorMessage = null)
            }
        }

        val pageToFetch = if (refresh) 1 else _employersState.value.currentPage
        val currentSearch = _employersState.value.searchQuery

        employersFetchJob = viewModelScope.launch {
            val result = repository.getEmployers(
                page = pageToFetch,
                perPage = 20,
                searchQuery = currentSearch,
                forceRefresh = refresh
            )

            result.onSuccess { paginatedData ->
                val newItems = paginatedData.items
                val currentEmployers = _employersState.value.employers
                val updatedList = if (refresh) {
                    newItems.distinctBy { it.id }
                } else {
                    (currentEmployers + newItems).distinctBy { it.id }
                }

                _employersState.value = _employersState.value.copy(
                    employers = updatedList,
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = null,
                    currentPage = pageToFetch + 1,
                    hasMorePages = paginatedData.hasMore,
                    totalCount = paginatedData.totalCount,
                    totalPages = paginatedData.totalPages
                )
            }.onFailure { error ->
                _employersState.value = _employersState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = if (_employersState.value.employers.isEmpty()) {
                        formatErrorMessage(error, "employers")
                    } else {
                        null
                    },
                    hasMorePages = _employersState.value.employers.isEmpty()
                )
            }
        }
    }

    fun onEmployerSearchChanged(query: String) {
        _employersState.value = _employersState.value.copy(searchQuery = query)
        employerDebounceJob?.cancel()
        employerDebounceJob = viewModelScope.launch {
            delay(200)
            loadEmployers(refresh = true)
        }
    }

    fun onEmployerSearchTriggered() {
        employerDebounceJob?.cancel()
        loadEmployers(refresh = true)
    }

    fun toggleEmployerBookmark(employer: Employer) {
        viewModelScope.launch {
            val isCurrentlyBookmarked = repository.isBookmarked(employer.id, "EMPLOYER")
            if (isCurrentlyBookmarked) {
                repository.removeBookmark(employer.id, "EMPLOYER")
            } else {
                repository.saveEmployerBookmark(employer)
            }
        }
    }

    fun getEmployerById(id: Long): Employer? {
        return _employersState.value.employers.find { it.id == id }
            ?: repository.getCachedEmployerById(id)
    }

    fun fetchEmployerById(id: Long, onResult: (Employer?) -> Unit) {
        viewModelScope.launch {
            val result = repository.getEmployerById(id)
            onResult(result.getOrNull())
        }
    }

    // ==========================================
    // 3. CANDIDATES LOGIC
    // ==========================================

    fun loadCandidates(refresh: Boolean = false) {
        val currentState = _candidatesState.value
        if (refresh) {
            candidatesFetchJob?.cancel()
            _candidatesState.value = currentState.copy(
                isRefreshing = true,
                isLoading = currentState.candidates.isEmpty(),
                errorMessage = null,
                currentPage = 1,
                hasMorePages = true
            )
        } else {
            if (currentState.isLoading || currentState.isLoadingMore || currentState.isRefreshing || !currentState.hasMorePages) {
                return
            }
            if (currentState.candidates.isEmpty()) {
                _candidatesState.value = currentState.copy(isLoading = true, errorMessage = null)
            } else {
                _candidatesState.value = currentState.copy(isLoadingMore = true, errorMessage = null)
            }
        }

        val pageToFetch = if (refresh) 1 else _candidatesState.value.currentPage
        val currentSearch = _candidatesState.value.searchQuery

        candidatesFetchJob = viewModelScope.launch {
            val result = repository.getCandidates(
                page = pageToFetch,
                perPage = 20,
                searchQuery = currentSearch,
                forceRefresh = refresh
            )

            result.onSuccess { paginatedData ->
                val newItems = paginatedData.items
                val currentCandidates = _candidatesState.value.candidates
                val updatedList = if (refresh) {
                    newItems.distinctBy { it.id }
                } else {
                    (currentCandidates + newItems).distinctBy { it.id }
                }

                _candidatesState.value = _candidatesState.value.copy(
                    candidates = updatedList,
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = null,
                    currentPage = pageToFetch + 1,
                    hasMorePages = paginatedData.hasMore,
                    totalCount = paginatedData.totalCount,
                    totalPages = paginatedData.totalPages
                )
            }.onFailure { error ->
                _candidatesState.value = _candidatesState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = if (_candidatesState.value.candidates.isEmpty()) {
                        formatErrorMessage(error, "candidates")
                    } else {
                        null
                    },
                    hasMorePages = _candidatesState.value.candidates.isEmpty()
                )
            }
        }
    }

    fun onCandidateSearchChanged(query: String) {
        _candidatesState.value = _candidatesState.value.copy(searchQuery = query)
        candidateDebounceJob?.cancel()
        candidateDebounceJob = viewModelScope.launch {
            delay(200)
            loadCandidates(refresh = true)
        }
    }

    fun onCandidateSearchTriggered() {
        candidateDebounceJob?.cancel()
        loadCandidates(refresh = true)
    }

    fun toggleCandidateBookmark(candidate: Candidate) {
        viewModelScope.launch {
            val isCurrentlyBookmarked = repository.isBookmarked(candidate.id, "CANDIDATE")
            if (isCurrentlyBookmarked) {
                repository.removeBookmark(candidate.id, "CANDIDATE")
            } else {
                repository.saveCandidateBookmark(candidate)
            }
        }
    }

    fun getCandidateById(id: Long): Candidate? {
        return _candidatesState.value.candidates.find { it.id == id }
            ?: repository.getCachedCandidateById(id)
    }

    fun fetchCandidateById(id: Long, onResult: (Candidate?) -> Unit) {
        viewModelScope.launch {
            val result = repository.getCandidateById(id)
            onResult(result.getOrNull())
        }
    }

    // ==========================================
    // GENERAL BOOKMARKS
    // ==========================================

    fun removeBookmark(id: Long, itemType: String) {
        viewModelScope.launch {
            repository.removeBookmark(id, itemType)
        }
    }

    fun isBookmarked(id: Long, itemType: String, bookmarksList: List<BookmarkEntity>): Boolean {
        return bookmarksList.any { it.id == id && it.itemType == itemType }
    }

    // ==========================================
    // 4. JOB APPLICATION LOGIC (WORDPRESS)
    // ==========================================

    private val _applicationState = MutableStateFlow(JobApplicationState())
    val applicationState: StateFlow<JobApplicationState> = _applicationState.asStateFlow()

    private val _appliedJobIds = MutableStateFlow<Set<Long>>(loadAppliedJobIds())
    val appliedJobIds: StateFlow<Set<Long>> = _appliedJobIds.asStateFlow()

    private fun loadAppliedJobIds(): Set<Long> {
        val raw = prefs.getStringSet("pref_applied_job_ids", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun isJobApplied(jobId: Long): Boolean {
        return _appliedJobIds.value.contains(jobId)
    }

    fun getSavedApplicantProfile(): ApplicantProfile {
        return ApplicantProfile(
            fullName = prefs.getString("pref_applicant_name", "") ?: "",
            email = prefs.getString("pref_applicant_email", "") ?: "",
            phone = prefs.getString("pref_applicant_phone", "") ?: "",
            experience = prefs.getString("pref_applicant_experience", "") ?: "",
            resumeUrl = prefs.getString("pref_applicant_resume_url", "") ?: ""
        )
    }

    fun submitJobApplication(
        job: JobListing,
        fullName: String,
        email: String,
        phone: String,
        experience: String,
        message: String,
        resumeUrl: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _applicationState.value = JobApplicationState(isSubmitting = true)

            // Save applicant profile for future use so inputs are remembered
            prefs.edit()
                .putString("pref_applicant_name", fullName.trim())
                .putString("pref_applicant_email", email.trim())
                .putString("pref_applicant_phone", phone.trim())
                .putString("pref_applicant_experience", experience.trim())
                .putString("pref_applicant_resume_url", resumeUrl.trim())
                .apply()

            val result = repository.submitJobApplicationToWordPress(
                job = job,
                fullName = fullName,
                email = email,
                phone = phone,
                experience = experience,
                message = message,
                resumeUrl = resumeUrl
            )

            result.onSuccess { successMsg ->
                val newSet = _appliedJobIds.value + job.id
                _appliedJobIds.value = newSet
                prefs.edit().putStringSet("pref_applied_job_ids", newSet.map { it.toString() }.toSet()).apply()

                // Persist application status notification in Room and dispatch system notification if enabled
                recordApplicationSubmittedNotification(job)

                _applicationState.value = JobApplicationState(
                    isSubmitting = false,
                    isSuccess = true,
                    submittedJobId = job.id
                )
                onComplete(true, successMsg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to submit application to WordPress. Please check your network and try again."
                _applicationState.value = JobApplicationState(
                    isSubmitting = false,
                    isSuccess = false,
                    errorMessage = msg,
                    submittedJobId = job.id
                )
                onComplete(false, msg)
            }
        }
    }

    fun resetApplicationState() {
        _applicationState.value = JobApplicationState()
    }

    private fun formatErrorMessage(error: Throwable, entity: String): String {
        val msg = error.localizedMessage?.trim() ?: ""
        return when {
            error is java.net.SocketTimeoutException || msg.contains("timeout", ignoreCase = true) ->
                "The BLOGSPUD server took too long to respond. Please check your connection and tap Retry."
            error is java.net.UnknownHostException || msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Unable to connect to blogspud.com. Please check your internet connection."
            error is java.net.ConnectException || msg.contains("Failed to connect", ignoreCase = true) ->
                "Could not reach blogspud.com right now. Please check your network and tap Retry."
            error is javax.net.ssl.SSLException || msg.contains("SSL", ignoreCase = true) || msg.contains("Trust anchor", ignoreCase = true) ->
                "Secure connection to blogspud.com failed. Please verify your device date/time and internet connection."
            error is com.squareup.moshi.JsonDataException || error is com.squareup.moshi.JsonEncodingException ->
                "Received an unexpected response while loading $entity. Please tap Retry."
            error is java.io.IOException ->
                "Network connection was interrupted while loading $entity. Please check your internet and tap Retry."
            msg.contains("HTTP 5", ignoreCase = true) || msg.contains("502") || msg.contains("503") || msg.contains("504") ->
                "blogspud.com is temporarily busy. Please wait a moment and tap Retry."
            msg.isNotBlank() && !msg.equals("timeout", ignoreCase = true) ->
                msg
            else ->
                "Unable to load $entity from BLOGSPUD. Please tap Retry."
        }
    }

    // --- Auth & Profile State ---
    private val _userAccount = MutableStateFlow(
        UserAccount(
            name = prefs.getString("pref_user_name", "") ?: "",
            email = prefs.getString("pref_user_email", "") ?: "",
            phone = prefs.getString("pref_user_phone", "") ?: "",
            role = prefs.getString("pref_user_role", "Candidate") ?: "Candidate",
            experience = prefs.getString("pref_user_exp", "") ?: "",
            companyName = prefs.getString("pref_user_company", "") ?: "",
            designation = prefs.getString("pref_user_desig", "") ?: "",
            skills = prefs.getString("pref_user_skills", "") ?: "",
            isLoggedIn = prefs.getBoolean("pref_user_is_logged_in", false)
        )
    )
    val userAccount: StateFlow<UserAccount> = _userAccount.asStateFlow()

    fun login(email: String, name: String = "", role: String = "Candidate") {
        val user = _userAccount.value.copy(
            email = email.trim(),
            name = if (name.isNotBlank()) name.trim() else email.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() },
            role = role,
            isLoggedIn = true
        )
        _userAccount.value = user
        prefs.edit()
            .putString("pref_user_name", user.name)
            .putString("pref_user_email", user.email)
            .putString("pref_user_role", user.role)
            .putBoolean("pref_user_is_logged_in", true)
            .apply()
    }

    fun register(name: String, email: String, phone: String, role: String, experience: String = "", company: String = "") {
        val user = UserAccount(
            name = name.trim(),
            email = email.trim(),
            phone = phone.trim(),
            role = role,
            experience = experience.trim(),
            companyName = company.trim(),
            isLoggedIn = true
        )
        _userAccount.value = user
        prefs.edit()
            .putString("pref_user_name", user.name)
            .putString("pref_user_email", user.email)
            .putString("pref_user_phone", user.phone)
            .putString("pref_user_role", user.role)
            .putString("pref_user_exp", user.experience)
            .putString("pref_user_company", user.companyName)
            .putBoolean("pref_user_is_logged_in", true)
            .apply()
    }

    fun logout() {
        _userAccount.value = UserAccount(isLoggedIn = false)
        prefs.edit().putBoolean("pref_user_is_logged_in", false).apply()
    }

    fun updateProfile(name: String, email: String, phone: String, experience: String, skills: String) {
        val user = _userAccount.value.copy(
            name = name.trim(),
            email = email.trim(),
            phone = phone.trim(),
            experience = experience.trim(),
            skills = skills.trim()
        )
        _userAccount.value = user
        prefs.edit()
            .putString("pref_user_name", user.name)
            .putString("pref_user_email", user.email)
            .putString("pref_user_phone", user.phone)
            .putString("pref_user_exp", user.experience)
            .putString("pref_user_skills", user.skills)
            .apply()
    }

    // --- Notifications Room Operations ---
    private fun seedInitialNotificationsIfEmpty() {
        viewModelScope.launch {
            if (!prefs.getBoolean("pref_notifications_seeded", false)) {
                val count = notificationDao.getUnreadCountSync()
                if (count == 0) {
                    val initialEntities = defaultNotifications.map { notif ->
                        NotificationEntity(
                            id = notif.id,
                            title = notif.title,
                            message = notif.message,
                            timestamp = System.currentTimeMillis() - (when (notif.id) {
                                "notif_1" -> 10 * 60 * 1000L
                                "notif_2" -> 2 * 3600 * 1000L
                                "notif_3" -> 24 * 3600 * 1000L
                                else -> 3 * 24 * 3600 * 1000L
                            }),
                            formattedTime = notif.timestamp,
                            isRead = notif.isRead,
                            category = notif.category,
                            relatedJobId = notif.relatedJobId,
                            location = notif.location,
                            companyName = notif.companyName
                        )
                    }
                    notificationDao.insertNotifications(initialEntities)
                    prefs.edit().putBoolean("pref_notifications_seeded", true).apply()
                }
            }
        }
    }

    fun markNotificationAsRead(id: String) {
        viewModelScope.launch {
            notificationDao.markAsRead(id)
        }
    }

    fun markAllNotificationsAsRead() {
        viewModelScope.launch {
            notificationDao.markAllAsRead()
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            notificationDao.deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            notificationDao.clearAll()
        }
    }

    /**
     * Records a verified application submission to the local Room database
     * and shows a heads-up system notification if user preferences allow.
     */
    fun recordApplicationSubmittedNotification(job: JobListing) {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            val notifId = "app_sub_${job.id}_$timestamp"
            val entity = NotificationEntity(
                id = notifId,
                title = "Application Submitted: ${job.title}",
                message = "Your job application has been successfully submitted to ${job.companyName} on BlogSpud.",
                timestamp = timestamp,
                formattedTime = "Just now",
                isRead = false,
                category = "Application",
                relatedJobId = job.id,
                companyName = job.companyName,
                location = job.location
            )
            notificationDao.insertNotification(entity)

            val pushEnabled = _settingsState.value.pushNotificationsEnabled
            val appAlertsEnabled = _settingsState.value.applicationStatusAlertsEnabled
            if (pushEnabled && appAlertsEnabled) {
                NotificationHelper.showNotification(
                    context = getApplication(),
                    notificationId = (notifId.hashCode() and 0x7FFFFFFF),
                    title = "Application Submitted: ${job.title}",
                    message = "Your application was sent to ${job.companyName}. You can track it under My Activity.",
                    category = "Application",
                    relatedJobId = job.id
                )
            }
        }
    }

    /**
     * Sends an immediate test notification to demonstrate and verify FCM / Push Notification
     * mechanics, notification channels, heads-up display, and Room persistence.
     */
    fun sendTestPushNotification(type: String = "job_alert") {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            val notifId = "test_${type}_$timestamp"
            val entity = when (type) {
                "application" -> NotificationEntity(
                    id = notifId,
                    title = "Application Status: Shortlisted",
                    message = "Your profile has been viewed and shortlisted for Merchandiser at Tiruppur Textile Exporters.",
                    timestamp = timestamp,
                    formattedTime = "Just now",
                    isRead = false,
                    category = "Application"
                )
                "employer" -> NotificationEntity(
                    id = notifId,
                    title = "New Candidate Application Received",
                    message = "A candidate with 4 years experience has applied for Quality Controller vacancy.",
                    timestamp = timestamp,
                    formattedTime = "Just now",
                    isRead = false,
                    category = "Employer"
                )
                "announcement" -> NotificationEntity(
                    id = notifId,
                    title = "📢 Textile & Apparel Job Drive",
                    message = "Special recruitment drive this weekend in Tiruppur and Coimbatore. 50+ garment manufacturers hiring.",
                    timestamp = timestamp,
                    formattedTime = "Just now",
                    isRead = false,
                    category = "General"
                )
                else -> NotificationEntity(
                    id = notifId,
                    title = "📢 New Jobs in Tiruppur!",
                    message = "Quality Controller jobs are now available. Check job details and apply on BlogSpud Jobs.",
                    timestamp = timestamp,
                    formattedTime = "Just now",
                    isRead = false,
                    category = "JobAlert",
                    location = "Tiruppur",
                    companyName = "Tex Exports India",
                    relatedJobId = _jobsState.value.jobs.firstOrNull()?.id
                )
            }
            notificationDao.insertNotification(entity)

            NotificationHelper.showNotification(
                context = getApplication(),
                notificationId = (notifId.hashCode() and 0x7FFFFFFF),
                title = entity.title,
                message = entity.message,
                category = entity.category,
                relatedJobId = entity.relatedJobId
            )
        }
    }

    // --- Settings Preferences Operations ---
    fun togglePushNotifications() {
        val newVal = !_settingsState.value.pushNotificationsEnabled
        _settingsState.value = _settingsState.value.copy(pushNotificationsEnabled = newVal)
        prefs.edit().putBoolean("pref_push_notifs", newVal).apply()
        BlogspudFirebaseMessagingService.subscribeToTopics(getApplication())
    }

    fun toggleNewJobAlerts() {
        val newVal = !_settingsState.value.newJobAlertsEnabled
        _settingsState.value = _settingsState.value.copy(newJobAlertsEnabled = newVal)
        prefs.edit().putBoolean("pref_notif_new_jobs", newVal).apply()
        BlogspudFirebaseMessagingService.subscribeToTopics(getApplication())
    }

    fun toggleApplicationAlerts() {
        val newVal = !_settingsState.value.applicationStatusAlertsEnabled
        _settingsState.value = _settingsState.value.copy(applicationStatusAlertsEnabled = newVal)
        prefs.edit().putBoolean("pref_notif_applications", newVal).apply()
    }

    fun toggleEmployerAlerts() {
        val newVal = !_settingsState.value.employerAlertsEnabled
        _settingsState.value = _settingsState.value.copy(employerAlertsEnabled = newVal)
        prefs.edit().putBoolean("pref_notif_employer", newVal).apply()
    }

    fun toggleGeneralAnnouncements() {
        val newVal = !_settingsState.value.generalAnnouncementsEnabled
        _settingsState.value = _settingsState.value.copy(generalAnnouncementsEnabled = newVal)
        prefs.edit().putBoolean("pref_notif_announcements", newVal).apply()
    }

    fun togglePreferredLocation(location: String) {
        val current = _settingsState.value.preferredLocations.toMutableSet()
        if (current.contains(location)) {
            current.remove(location)
        } else {
            current.add(location)
        }
        _settingsState.value = _settingsState.value.copy(preferredLocations = current)
        prefs.edit().putStringSet("pref_preferred_locations", current).apply()
    }

    fun togglePreferredCategory(category: String) {
        val current = _settingsState.value.preferredCategories.toMutableSet()
        if (current.contains(category)) {
            current.remove(category)
        } else {
            current.add(category)
        }
        _settingsState.value = _settingsState.value.copy(preferredCategories = current)
        prefs.edit().putStringSet("pref_preferred_categories", current).apply()
    }

    fun toggleWhatsappAlerts() {
        val newVal = !_settingsState.value.whatsappJobAlertsEnabled
        _settingsState.value = _settingsState.value.copy(whatsappJobAlertsEnabled = newVal)
        prefs.edit().putBoolean("pref_whatsapp_alerts", newVal).apply()
    }

    fun toggleDailyJobDigest() {
        val newVal = !_settingsState.value.dailyJobDigest
        _settingsState.value = _settingsState.value.copy(dailyJobDigest = newVal)
        prefs.edit().putBoolean("pref_daily_digest", newVal).apply()
    }

    fun clearLocalCache(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            loadJobs(refresh = true)
            onComplete()
        }
    }
}
