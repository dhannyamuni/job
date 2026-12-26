package com.tnblogspud.com.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AdMobBannerView
import com.tnblogspud.com.ui.components.AdMobNativeAdView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.EmptyStateView
import com.tnblogspud.com.ui.components.ErrorStateView
import com.tnblogspud.com.ui.components.JobFilterBottomSheet
import com.tnblogspud.com.ui.components.JobListingCard
import com.tnblogspud.com.ui.components.JobSearchBarWithFilters
import com.tnblogspud.com.ui.components.SearchBarWithFilters
import com.tnblogspud.com.ui.components.WhatsAppHeaderIconButton
import com.tnblogspud.com.ui.components.WhatsAppJobPostBanner
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import com.tnblogspud.com.ui.components.WhatsAppJobPostFab
import com.tnblogspud.com.util.AdMobConfig
import com.tnblogspud.com.util.InterstitialAdHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsScreen(
    viewModel: BlogspudViewModel,
    onNavigateToJob: (Long) -> Unit,
    onMenuClick: (() -> Unit)? = null,
    onNotificationsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotifs = remember(notifications) { notifications.count { !it.isRead } }

    val context = LocalContext.current
    val activity = context as? Activity ?: (context as? ContextWrapper)?.baseContext as? Activity

    val pullRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 4 }
    }

    // Pagination: trigger next page when user scrolls near the end
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0)
            totalItems > 0 && lastVisibleItemIndex >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore, jobsState.jobs.size, jobsState.hasMorePages, jobsState.isLoadingMore) {
        if (shouldLoadMore && jobsState.hasMorePages && !jobsState.isLoadingMore && !jobsState.isLoading) {
            viewModel.loadJobs(refresh = false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // App Header
            AppHeader(
                title = "BLOGSPUD",
                subtitle = when {
                    jobsState.hasSearchOrFilters -> {
                        val totalLoaded = maxOf(jobsState.totalCount, jobsState.jobs.size)
                        if (totalLoaded > 0) {
                            "${jobsState.displayJobs.size} of $totalLoaded Matching Jobs"
                        } else {
                            "${jobsState.displayJobs.size} Matching Jobs"
                        }
                    }
                    jobsState.totalCount > 0 -> "${jobsState.totalCount} Active Vacancies"
                    jobsState.jobs.isNotEmpty() -> "${jobsState.jobs.size} Active Vacancies"
                    else -> "Find Your Dream Role"
                },
                showJobsBadge = true,
                badgeText = "JOBS",
                onMenuClick = onMenuClick,
                actions = {
                    if (onNotificationsClick != null) {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.testTag("header_notifications_btn")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifs > 0) {
                                        Badge { Text(unreadNotifs.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                    WhatsAppHeaderIconButton()
                    IconButton(
                        onClick = { viewModel.loadJobs(refresh = true) },
                        modifier = Modifier.testTag("refresh_jobs_btn")
                    ) {
                        if (jobsState.isLoading || jobsState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("header_jobs_circular_progress"),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh jobs",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )

            // Rich Search Bar with live WordPress Job Type & Categories filters
            JobSearchBarWithFilters(
                searchQuery = jobsState.searchQuery,
                onSearchQueryChange = { viewModel.onJobSearchChanged(it) },
                onSearchTriggered = { viewModel.onJobSearchTriggered() },
                selectedLocation = jobsState.selectedLocation,
                selectedIndustry = jobsState.selectedIndustry,
                selectedJobType = jobsState.selectedJobType,
                activeFilterCount = jobsState.activeFilterCount,
                onOpenFilterSheet = { tabIndex -> viewModel.showFilterSheet(tabIndex) },
                onClearLocation = { viewModel.clearLocationFilter() },
                onClearIndustry = { viewModel.clearIndustryFilter() },
                onClearJobType = { viewModel.clearJobTypeFilter() },
                onClearAllFilters = { viewModel.clearAllFilters() },
                placeholderText = "Search jobs by title, keyword, company...",
                availableCategories = jobsState.availableIndustries,
                availableJobTypes = jobsState.availableJobTypes,
                isLoadingFilters = jobsState.isLoadingFilters,
                onSelectCategoryItem = { viewModel.selectIndustryFilter(it) },
                onSelectJobTypeItem = { viewModel.selectJobTypeFilter(it) },
                quickCategories = jobsState.categories,
                selectedCategory = jobsState.selectedCategory.ifEmpty { "All" },
                onCategorySelected = { viewModel.onJobCategorySelected(it) },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            // Live Search & Filter Results Summary Bar
            AnimatedVisibility(
                visible = jobsState.hasSearchOrFilters && jobsState.jobs.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("active_search_results_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val totalPool = maxOf(jobsState.totalCount, jobsState.jobs.size)
                    val summaryText = if (jobsState.isLoadingMore) {
                        "Showing ${jobsState.displayJobs.size} matches (loaded ${jobsState.jobs.size} of $totalPool)..."
                    } else {
                        "Showing ${jobsState.displayJobs.size} of $totalPool jobs"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (jobsState.isLoadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.8.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { viewModel.clearAllFilters() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .testTag("clear_search_results_bar_btn")
                    ) {
                        Text(
                            text = "Clear all",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Dynamic Updating Status with Circular Progress Indicator while waiting for WordPress API response
            AnimatedVisibility(
                visible = jobsState.isLoading && jobsState.jobs.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("updating_jobs_indicator_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(14.dp)
                            .testTag("job_feed_updating_circular_progress"),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Fetching BLOGSPUD updates...",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Feed Content
            PullToRefreshBox(
                isRefreshing = jobsState.isRefreshing,
                onRefresh = { viewModel.loadJobs(refresh = true) },
                state = pullRefreshState,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when {
                    (jobsState.isLoading || jobsState.isRefreshing) && jobsState.jobs.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("jobs_loading_container"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("job_feed_circular_progress"),
                                    strokeWidth = 3.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Loading jobs from BLOGSPUD...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Connecting to blogspud.com",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    jobsState.errorMessage != null && jobsState.jobs.isEmpty() -> {
                        ErrorStateView(
                            errorMessage = jobsState.errorMessage ?: "Failed to load jobs from blogspud.com",
                            onRetry = { viewModel.loadJobs(refresh = true) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    jobsState.displayJobs.isEmpty() -> {
                        val subtitleText = when {
                            jobsState.isLoadingMore -> {
                                "Checking remaining WordPress pages (${jobsState.jobs.size} of ${maxOf(jobsState.totalCount, jobsState.jobs.size)} jobs scanned)..."
                            }
                            jobsState.hasActiveFilters && jobsState.searchQuery.isNotBlank() -> {
                                val filterNames = listOfNotNull(
                                    jobsState.selectedLocation?.name,
                                    jobsState.selectedIndustry?.name,
                                    jobsState.selectedJobType?.name
                                ).joinToString(", ")
                                "No jobs match '${jobsState.searchQuery.trim()}' with filters ($filterNames). Try clearing a filter or using broader keywords."
                            }
                            jobsState.hasActiveFilters -> {
                                val filterNames = listOfNotNull(
                                    jobsState.selectedLocation?.name,
                                    jobsState.selectedIndustry?.name,
                                    jobsState.selectedJobType?.name
                                ).joinToString(", ")
                                "No jobs match your selected filters ($filterNames). Try clearing or adjusting your filters."
                            }
                            jobsState.searchQuery.isNotBlank() -> {
                                "No jobs match '${jobsState.searchQuery.trim()}'. Try another title or keyword."
                            }
                            else -> {
                                "No jobs currently available on blogspud.com."
                            }
                        }
                        EmptyStateView(
                            title = if (jobsState.isLoadingMore) "Searching All Jobs..." else "No Matching Jobs",
                            subtitle = subtitleText,
                            actionLabel = if (jobsState.hasSearchOrFilters) "Clear Search & Filters" else "Refresh Jobs",
                            onAction = {
                                if (jobsState.hasSearchOrFilters) {
                                    viewModel.clearAllFilters()
                                } else {
                                    viewModel.loadJobs(refresh = true)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("jobs_feed_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 88.dp)
                        ) {
                            // WhatsApp Job Posting Enquiry Banner Card
                            item(key = "whatsapp_job_post_banner") {
                                WhatsAppJobPostBanner(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }

                            itemsIndexed(
                                items = jobsState.displayJobs,
                                key = { _, job -> job.id }
                            ) { index, job ->
                                val isBookmarked = viewModel.isBookmarked(job.id, "JOB", bookmarks)
                                JobListingCard(
                                    job = job,
                                    isBookmarked = isBookmarked,
                                    onBookmarkToggle = { viewModel.toggleJobBookmark(job) },
                                    onClick = {
                                        InterstitialAdHelper.onJobDetailOpened(activity) {
                                            onNavigateToJob(job.id)
                                        }
                                    }
                                )

                                // Ad Insertion:
                                // 1. Responsive banner ad between groups of 4 jobs (e.g. after index 3, 7...)
                                // 2. Native feed ad after 2nd item
                                if ((index + 1) % 4 == 0) {
                                    AdMobBannerView(
                                        adUnitId = AdMobConfig.bannerAdUnitId,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                } else if ((index + 1) % 2 == 0) {
                                    AdMobNativeAdView(
                                        adUnitId = AdMobConfig.nativeFeedAdUnitId,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }

                            // Automatic pagination progress & fallback Load More action
                            if (jobsState.hasMorePages || jobsState.isLoadingMore) {
                                item(key = "jobs_pagination_section") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("jobs_pagination_container"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (jobsState.isLoadingMore) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .testTag("job_feed_pagination_circular_progress"),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                val progressLabel = if (jobsState.totalCount > jobsState.displayJobs.size) {
                                                    "Loading vacancies (${jobsState.displayJobs.size} of ${jobsState.totalCount})..."
                                                } else {
                                                    "Loading more vacancies..."
                                                }
                                                Text(
                                                    text = progressLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            androidx.compose.material3.Button(
                                                onClick = { viewModel.loadJobs(refresh = false) },
                                                shape = RoundedCornerShape(0.dp),
                                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(42.dp)
                                                    .testTag("load_more_jobs_btn")
                                            ) {
                                                Text(
                                                    text = "Load More Vacancies",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (jobsState.displayJobs.isNotEmpty()) {
                                item(key = "jobs_pagination_complete") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Showing all ${jobsState.displayJobs.size} active vacancies",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom floating actions: Clean circular WhatsApp FAB & Scroll To Top (positioned safely above banner)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = showScrollToTop,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        FloatingActionButton(
                            onClick = {
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scroll_to_top_jobs")
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "Scroll to top",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    WhatsAppJobPostFab()
                }
            }

            // Dedicated Responsive Adaptive AdMob Banner Area (above bottom navigation, below job feed)
            AdMobBannerView(
                adUnitId = AdMobConfig.bannerAdUnitId,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jobs_screen_bottom_banner")
            )
        }

        // WordPress REST API Filter Bottom Sheet for Location, Industry, and Job Type
        if (jobsState.isFilterSheetVisible) {
            JobFilterBottomSheet(
                selectedLocation = jobsState.selectedLocation,
                selectedIndustry = jobsState.selectedIndustry,
                selectedJobType = jobsState.selectedJobType,
                availableLocations = jobsState.availableLocations,
                availableIndustries = jobsState.availableIndustries,
                availableJobTypes = jobsState.availableJobTypes,
                isLoadingFilters = jobsState.isLoadingFilters,
                initialTab = jobsState.activeFilterTab,
                onDismissRequest = { viewModel.dismissFilterSheet() },
                onApplyFilters = { loc, ind, type -> viewModel.applyFilters(loc, ind, type) },
                onClearAllFilters = { viewModel.clearAllFilters() }
            )
        }
    }
}
