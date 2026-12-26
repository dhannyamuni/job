package com.tnblogspud.com.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AdMobBannerView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.JobListingCard
import com.tnblogspud.com.ui.theme.ActionGreen
import com.tnblogspud.com.util.AdMobConfig

import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import com.tnblogspud.com.data.api.JobListing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyActivityScreen(
    viewModel: BlogspudViewModel,
    onNavigateToJob: (Long) -> Unit,
    onBrowseJobs: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val jobsState by viewModel.jobsState.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val appliedJobIds by viewModel.appliedJobIds.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Applied Jobs, 1 = Saved Jobs
    val fetchedAppliedJobs = remember { mutableStateMapOf<Long, JobListing>() }

    // Ensure persisted applied jobs not currently in the loaded page are fetched so they stay visible
    LaunchedEffect(appliedJobIds, jobsState.jobs, jobsState.homeRecommendedJobs) {
        appliedJobIds.forEach { id ->
            val cached = viewModel.getJobById(id)
            if (cached != null) {
                fetchedAppliedJobs[id] = cached
            } else if (!fetchedAppliedJobs.containsKey(id)) {
                viewModel.fetchJobById(id) { fetched ->
                    if (fetched != null) {
                        fetchedAppliedJobs[id] = fetched
                    }
                }
            }
        }
    }

    // Build complete Saved Jobs list from Room bookmarks (even if not in current API page)
    val savedJobs = remember(bookmarks, jobsState.jobs, jobsState.homeRecommendedJobs) {
        bookmarks
            .filter { it.itemType == "JOB" }
            .map { entity ->
                viewModel.getJobById(entity.id) ?: JobListing(
                    id = entity.id,
                    title = entity.title,
                    companyName = entity.subtitle.ifBlank { "Direct Employer" },
                    companyLogoUrl = entity.imageUrl,
                    location = entity.location.ifBlank { "Tamil Nadu" },
                    salary = entity.tagInfo
                )
            }
    }

    val appliedJobs = remember(appliedJobIds, jobsState.jobs, jobsState.homeRecommendedJobs, fetchedAppliedJobs.size) {
        appliedJobIds.mapNotNull { id ->
            viewModel.getJobById(id) ?: fetchedAppliedJobs[id]
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppHeader(
            title = "MY ACTIVITY",
            subtitle = "${appliedJobs.size} Applied • ${savedJobs.size} Saved",
            showJobsBadge = true,
            badgeText = "ACTIVITY",
            onMenuClick = onMenuClick
        )

        // Activity Tabs: Applied Jobs vs Saved Jobs
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = "Applied (${appliedJobs.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                },
                modifier = Modifier.testTag("tab_activity_applied")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "Saved (${savedJobs.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                },
                modifier = Modifier.testTag("tab_activity_saved")
            )
        }

        if (selectedTab == 0) {
            // APPLIED JOBS LIST
            if (appliedJobs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AssignmentTurnedIn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Applications Yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Jobs you apply for via BlogSpud will appear here with live tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onBrowseJobs,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Browse Top Vacancies")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp)
                ) {
                    items(appliedJobs, key = { it.id }) { job ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .clickable { onNavigateToJob(job.id) }
                                .testTag("applied_job_card_${job.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = job.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ActionGreen.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "Submitted",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = ActionGreen
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${job.companyName} • ${job.location}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Salary: ${com.tnblogspud.com.data.api.WpParserUtils.formatSalaryToRupees(job.salary)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        // Responsive Banner Ad: Placed at bottom of screen, above navigation bar
                        AdMobBannerView(
                            adUnitId = AdMobConfig.bannerAdUnitId,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        } else {
            // SAVED JOBS LIST
            if (savedJobs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Saved Jobs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the heart icon on any job card to save it here for later.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onBrowseJobs,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Find Jobs to Save")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp)
                ) {
                    items(savedJobs, key = { it.id }) { job ->
                        JobListingCard(
                            job = job,
                            isBookmarked = true,
                            onBookmarkToggle = { viewModel.toggleJobBookmark(job) },
                            onClick = { onNavigateToJob(job.id) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        // Responsive Banner Ad: Placed at bottom of screen, above navigation bar
                        AdMobBannerView(
                            adUnitId = AdMobConfig.bannerAdUnitId,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}
