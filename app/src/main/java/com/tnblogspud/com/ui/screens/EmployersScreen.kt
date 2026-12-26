package com.tnblogspud.com.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AdMobNativeAdView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.EmptyStateView
import com.tnblogspud.com.ui.components.EmployerCard
import com.tnblogspud.com.ui.components.ErrorStateView
import com.tnblogspud.com.ui.components.SearchBarWithFilters
import com.tnblogspud.com.ui.components.ShimmerFeedList
import com.tnblogspud.com.ui.components.WhatsAppHeaderIconButton
import com.tnblogspud.com.ui.components.WhatsAppJobPostBanner
import com.tnblogspud.com.ui.components.WhatsAppJobPostFab
import com.tnblogspud.com.util.AdMobConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployersScreen(
    viewModel: BlogspudViewModel,
    onNavigateToEmployer: (Long) -> Unit,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.employersState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    val pullRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensureEmployersLoaded()
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItemIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItemIndex >= totalItems - 4
        }
    }

    LaunchedEffect(shouldLoadMore, state.employers.size, state.hasMorePages, state.isLoadingMore) {
        if (shouldLoadMore && !state.isLoadingMore && state.hasMorePages && !state.isLoading) {
            viewModel.loadEmployers(refresh = false)
        }
    }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 4 }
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
                subtitle = if (state.totalCount > 0) "${state.totalCount} Registered Companies" else "Featured Hiring Companies",
                showJobsBadge = true,
                badgeText = "EMPLOYERS",
                onMenuClick = onMenuClick,
                actions = {
                    WhatsAppHeaderIconButton()
                    IconButton(
                        onClick = { viewModel.loadEmployers(refresh = true) },
                        modifier = Modifier.testTag("refresh_employers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh Employers",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )

            // Search bar
            SearchBarWithFilters(
                query = state.searchQuery,
                onQueryChange = { viewModel.onEmployerSearchChanged(it) },
                onSearch = { viewModel.onEmployerSearchTriggered() },
                placeholderText = "Search employers by name or industry...",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // Content Area with Pull-To-Refresh
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.loadEmployers(refresh = true) },
                state = pullRefreshState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    state.isLoading && state.employers.isEmpty() -> {
                        ShimmerFeedList(modifier = Modifier.fillMaxSize())
                    }
                    state.errorMessage != null && state.employers.isEmpty() -> {
                        ErrorStateView(
                            errorMessage = state.errorMessage ?: "Failed to load employers from blogspud.com",
                            onRetry = { viewModel.loadEmployers(refresh = true) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    state.employers.isEmpty() -> {
                        EmptyStateView(
                            title = "No Employers Found",
                            subtitle = if (state.searchQuery.isNotBlank()) {
                                "No employers match '${state.searchQuery}'. Try another search query."
                            } else {
                                "No registered employers found on blogspud.com."
                            },
                            actionLabel = "Refresh Employers",
                            onAction = { viewModel.loadEmployers(refresh = true) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("employers_list"),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)
                        ) {
                            // WhatsApp Job Posting Enquiry Banner Card
                            item(key = "whatsapp_employer_job_post_banner") {
                                WhatsAppJobPostBanner(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            itemsIndexed(
                                items = state.employers,
                                key = { _, employer -> employer.id }
                            ) { index, employer ->
                                val isBookmarked = viewModel.isBookmarked(employer.id, "EMPLOYER", bookmarks)
                                EmployerCard(
                                    employer = employer,
                                    isBookmarked = isBookmarked,
                                    onBookmarkToggle = { viewModel.toggleEmployerBookmark(employer) },
                                    onClick = { onNavigateToEmployer(employer.id) }
                                )

                                // General List Native Ad: Insert native advanced ad at every 5th position
                                if ((index + 1) % 5 == 0) {
                                    AdMobNativeAdView(
                                        adUnitId = AdMobConfig.nativeListDetailAdUnitId,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }

                            if (state.isLoadingMore) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom floating action bar: WhatsApp Post Job FAB & Scroll To Top
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WhatsAppJobPostFab()

            androidx.compose.animation.AnimatedVisibility(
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
                        .testTag("scroll_to_top_employers")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Scroll to top",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
