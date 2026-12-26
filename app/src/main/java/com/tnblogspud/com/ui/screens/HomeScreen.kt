package com.tnblogspud.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AdMobBannerView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.JobFilterBottomSheet
import com.tnblogspud.com.ui.components.JobListingCard
import com.tnblogspud.com.ui.components.WhatsAppIcon
import com.tnblogspud.com.ui.components.WhatsAppJobPostBanner
import com.tnblogspud.com.ui.theme.ActionGreen
import com.tnblogspud.com.ui.theme.WhatsAppGreen
import com.tnblogspud.com.util.AdMobConfig
import com.tnblogspud.com.util.WhatsAppHelper

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BlogspudViewModel,
    onNavigateToJob: (Long) -> Unit,
    onViewAllJobs: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val jobsState by viewModel.jobsState.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val userAccount by viewModel.userAccount.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    val bookmarkedIds = remember(bookmarks) {
        bookmarks.filter { it.itemType == "JOB" }.map { it.id }.toSet()
    }
    val unreadNotifs = remember(notifications) {
        notifications.count { !it.isRead }
    }

    // Recommended jobs for the candidate in Tamil Nadu, isolated from active All Jobs search pollution
    val recommendedJobs: List<JobListing> = remember(jobsState.homeRecommendedJobs, jobsState.jobs, userAccount) {
        val sourceJobs = jobsState.homeRecommendedJobs.ifEmpty { jobsState.jobs }
        val all = sourceJobs
            .distinctBy { it.id }
            .filterNot { it.isExpired }
            .filter { it.title.isNotBlank() }

        if (all.isEmpty()) return@remember emptyList()

        if (userAccount.isLoggedIn && (userAccount.skills.isNotBlank() || userAccount.role.isNotBlank())) {
            val matched = all.filter { j ->
                (userAccount.role.isNotBlank() && (j.title.contains(userAccount.role, ignoreCase = true) ||
                    j.category.contains(userAccount.role, ignoreCase = true))) ||
                (userAccount.skills.isNotBlank() && j.skills.contains(userAccount.skills, ignoreCase = true))
            }
            if (matched.size >= 6) matched.take(6)
            else (matched + all.filterNot { matched.contains(it) }).take(6)
        } else {
            all.take(6)
        }
    }

    // Filter count active badge
    val activeFilterCount = remember(jobsState.selectedLocation, jobsState.selectedIndustry, jobsState.selectedJobType) {
        var count = 0
        if (jobsState.selectedLocation != null) count++
        if (jobsState.selectedIndustry != null) count++
        if (jobsState.selectedJobType != null) count++
        count
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header with Logo, Tagline "Find Jobs in Tamil Nadu", Menu & Notifications
            AppHeader(
                title = "BLOGSPUD",
                subtitle = if (userAccount.isLoggedIn) "Welcome, ${userAccount.name.take(16)} • Find Jobs in Tamil Nadu" else "Find Jobs in Tamil Nadu",
                showJobsBadge = true,
                badgeText = "JOBS",
                onMenuClick = onMenuClick,
                actions = {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs > 0) {
                                    Badge(containerColor = ActionGreen) {
                                        Text(unreadNotifs.toString())
                                    }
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
            )

            PullToRefreshBox(
                isRefreshing = jobsState.isRefreshing,
                onRefresh = { viewModel.loadJobs(refresh = true) },
                modifier = Modifier.fillMaxSize()
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_scroll_container"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp)
            ) {
                // 2. Search Bar with placeholder "Search jobs, companies, skills..." and filter action
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("home_search_bar"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onViewAllJobs() }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (jobsState.searchQuery.isNotBlank()) jobsState.searchQuery else "Search jobs, companies, skills...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (jobsState.searchQuery.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Working filter button with 48dp accessible touch target and active filter count badge
                                IconButton(
                                    onClick = { viewModel.showFilterSheet(0) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_filter_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (activeFilterCount > 0) {
                                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                    Text(activeFilterCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (activeFilterCount > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Tune,
                                                    contentDescription = "Job Filters",
                                                    tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2b. Horizontally scrollable job categories (Merchandiser, Tailoring & Sewing, Quality / QC, Knitting, Production, HR, etc.)
                item {
                    val popularRoles = listOf(
                        "Merchandiser",
                        "Production",
                        "Quality Control",
                        "HR",
                        "Fabric",
                        "Garment Cutting",
                        "Garment Finishing",
                        "Pattern Master",
                        "CAD",
                        "Tailor",
                        "Knitting",
                        "Accountant"
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)
                    ) {
                        items(popularRoles) { role ->
                            val isSelected = jobsState.searchQuery.equals(role, ignoreCase = true) ||
                                (jobsState.selectedIndustry?.name?.equals(role, ignoreCase = true) == true)

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable {
                                        viewModel.onJobSearchChanged(role)
                                        onViewAllJobs()
                                    }
                                    .testTag("home_chip_${role.take(6).lowercase()}")
                            ) {
                                Text(
                                    text = role,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Compact & Attractive WhatsApp Job Alerts Banner
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("whatsapp_job_alerts_banner")
                            .clickable {
                                WhatsAppHelper.openWhatsAppForJobAlerts(context)
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.4f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            WhatsAppGreen.copy(alpha = 0.12f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(38.dp),
                                        shape = CircleShape,
                                        color = WhatsAppGreen
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            WhatsAppIcon(
                                                modifier = Modifier.size(22.dp),
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = "Get Job Alerts on WhatsApp",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Receive relevant vacancies from employers",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = WhatsAppGreen,
                                    modifier = Modifier.clickable {
                                        WhatsAppHelper.openWhatsAppForJobAlerts(context)
                                    }
                                ) {
                                    Text(
                                        text = "Subscribe",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Live AdMob Banner View (placed cleanly without covering content)
                item {
                    AdMobBannerView(
                        adUnitId = AdMobConfig.bannerAdUnitId,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                }

                // 5. Recommended Jobs Section Header: "Recommended Jobs" + "View All" Link
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Recommended Jobs",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Top vacancies matching your skills in Tamil Nadu",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        TextButton(
                            onClick = onViewAllJobs,
                            modifier = Modifier.testTag("home_view_all_btn")
                        ) {
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 6. Recommended Jobs List / Loading / Empty States
                if (jobsState.isLoading && recommendedJobs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                } else if (recommendedJobs.isEmpty()) {
                    item {
                        val hasError = !jobsState.errorMessage.isNullOrBlank()
                        val hasFilters = jobsState.hasActiveFilters || jobsState.searchQuery.isNotBlank()
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Work,
                                    contentDescription = null,
                                    tint = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = when {
                                        hasError -> "Unable to Load Vacancies"
                                        hasFilters -> "No Matching Vacancies Found"
                                        else -> "No Recommended Vacancies Yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        hasError -> jobsState.errorMessage ?: "Please check your internet connection and retry."
                                        hasFilters -> "Try clearing your active search or filters to see all available vacancies."
                                        else -> "Tap refresh to fetch the latest textile and industrial vacancies from blogspud.com"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hasFilters) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearAllFilters() },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Clear Filters")
                                        }
                                    }
                                    Button(
                                        onClick = { viewModel.loadJobs(refresh = true) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (hasError) "Retry" else "Refresh Vacancies")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Clean, professional job cards matching all prompt specifications
                    items(recommendedJobs, key = { it.id }) { job ->
                        JobListingCard(
                            job = job,
                            isBookmarked = bookmarkedIds.contains(job.id),
                            onBookmarkToggle = { viewModel.toggleJobBookmark(job) },
                            onClick = { onNavigateToJob(job.id) }
                        )
                    }
                }

                // 7. Bottom Section: WhatsApp Employer Recruitment Banner & Footer AdMob
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    WhatsAppJobPostBanner()
                    AdMobBannerView(
                        adUnitId = AdMobConfig.bannerAdUnitId,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
            }
        }

        // Search Filter Bottom Sheet for job role, location, category, and employment type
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
                onApplyFilters = { loc, ind, type ->
                    viewModel.applyFilters(loc, ind, type)
                    onViewAllJobs()
                },
                onClearAllFilters = { viewModel.clearAllFilters() }
            )
        }
    }
}
