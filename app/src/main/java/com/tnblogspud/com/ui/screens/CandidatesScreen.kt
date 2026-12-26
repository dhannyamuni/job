package com.tnblogspud.com.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.tnblogspud.com.ui.components.CandidateCard
import com.tnblogspud.com.ui.components.EmptyStateView
import com.tnblogspud.com.ui.components.ErrorStateView
import com.tnblogspud.com.ui.components.SearchBarWithFilters
import com.tnblogspud.com.ui.components.ShimmerFeedList
import com.tnblogspud.com.ui.components.WhatsAppHeaderIconButton
import com.tnblogspud.com.util.AdMobConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CandidatesScreen(
    viewModel: BlogspudViewModel,
    onNavigateToCandidate: (Long) -> Unit,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.candidatesState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    val pullRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensureCandidatesLoaded()
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItemIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItemIndex >= totalItems - 4
        }
    }

    LaunchedEffect(shouldLoadMore, state.candidates.size, state.hasMorePages, state.isLoadingMore) {
        if (shouldLoadMore && !state.isLoadingMore && state.hasMorePages && !state.isLoading) {
            viewModel.loadCandidates(refresh = false)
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
                subtitle = if (state.totalCount > 0) "${state.totalCount} Job Seekers" else "Explore Top Talent",
                showJobsBadge = true,
                badgeText = "CANDIDATES",
                onMenuClick = onMenuClick,
                actions = {
                    WhatsAppHeaderIconButton()
                    IconButton(
                        onClick = { viewModel.loadCandidates(refresh = true) },
                        modifier = Modifier.testTag("refresh_candidates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh Candidates",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )

            // Search bar
            SearchBarWithFilters(
                query = state.searchQuery,
                onQueryChange = { viewModel.onCandidateSearchChanged(it) },
                onSearch = { viewModel.onCandidateSearchTriggered() },
                placeholderText = "Search candidates by role or skills...",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // Content Area with Pull-To-Refresh
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.loadCandidates(refresh = true) },
                state = pullRefreshState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    state.isLoading && state.candidates.isEmpty() -> {
                        ShimmerFeedList(modifier = Modifier.fillMaxSize())
                    }
                    state.errorMessage != null && state.candidates.isEmpty() -> {
                        ErrorStateView(
                            errorMessage = state.errorMessage ?: "Failed to load candidates from blogspud.com",
                            onRetry = { viewModel.loadCandidates(refresh = true) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    state.candidates.isEmpty() -> {
                        EmptyStateView(
                            title = "No Candidates Found",
                            subtitle = if (state.searchQuery.isNotBlank()) {
                                "No candidates match '${state.searchQuery}'. Try another search query."
                            } else {
                                "No registered candidates found on blogspud.com."
                            },
                            actionLabel = "Refresh Candidates",
                            onAction = { viewModel.loadCandidates(refresh = true) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("candidates_list"),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)
                        ) {
                            itemsIndexed(
                                items = state.candidates,
                                key = { _, candidate -> candidate.id }
                            ) { index, candidate ->
                                val isBookmarked = viewModel.isBookmarked(candidate.id, "CANDIDATE", bookmarks)
                                CandidateCard(
                                    candidate = candidate,
                                    isBookmarked = isBookmarked,
                                    onBookmarkToggle = { viewModel.toggleCandidateBookmark(candidate) },
                                    onClick = { onNavigateToCandidate(candidate.id) }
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

        // Scroll to Top Floating Action Button
        androidx.compose.animation.AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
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
                    .testTag("scroll_to_top_candidates")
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
