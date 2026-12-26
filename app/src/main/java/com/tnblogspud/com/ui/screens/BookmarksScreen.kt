package com.tnblogspud.com.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tnblogspud.com.data.db.BookmarkEntity
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.components.AdMobNativeAdView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.components.EmptyStateView
import com.tnblogspud.com.util.AdMobConfig
import com.tnblogspud.com.util.InterstitialAdHelper

@Composable
fun BookmarksScreen(
    viewModel: BlogspudViewModel,
    onNavigateToJob: (Long) -> Unit,
    onNavigateToEmployer: (Long) -> Unit,
    onNavigateToCandidate: (Long) -> Unit,
    onBrowseJobs: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf("ALL") }

    val context = LocalContext.current
    val activity = context as? Activity ?: (context as? ContextWrapper)?.baseContext as? Activity

    val filteredList = remember(bookmarks, selectedFilter) {
        when (selectedFilter) {
            "JOB" -> bookmarks.filter { it.itemType == "JOB" }
            "EMPLOYER" -> bookmarks.filter { it.itemType == "EMPLOYER" }
            "CANDIDATE" -> bookmarks.filter { it.itemType == "CANDIDATE" }
            else -> bookmarks
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Header Banner
        AppHeader(
            title = "BLOGSPUD",
            subtitle = "${bookmarks.size} Bookmarked Records",
            showJobsBadge = true,
            badgeText = "SAVED",
            onMenuClick = onMenuClick
        )

        // Filter chips: All, Jobs, Employers, Candidates
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "All (${bookmarks.size})",
                "JOB" to "Jobs (${bookmarks.count { it.itemType == "JOB" }})",
                "EMPLOYER" to "Employers (${bookmarks.count { it.itemType == "EMPLOYER" }})",
                "CANDIDATE" to "Candidates (${bookmarks.count { it.itemType == "CANDIDATE" }})"
            ).forEach { (type, label) ->
                FilterChip(
                    selected = selectedFilter == type,
                    onClick = { selectedFilter = type },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(0.dp)
                )
            }
        }

        if (filteredList.isEmpty()) {
            EmptyStateView(
                title = "No Saved Items",
                subtitle = when (selectedFilter) {
                    "JOB" -> "You haven't saved any job postings yet."
                    "EMPLOYER" -> "You haven't saved any employer profiles yet."
                    "CANDIDATE" -> "You haven't saved any candidate profiles yet."
                    else -> "Items you bookmark while browsing jobs, employers, and candidates will appear here."
                },
                actionLabel = "Explore Jobs",
                onAction = onBrowseJobs,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bookmarks_list"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(
                    items = filteredList,
                    key = { _, item -> "${item.id}_${item.itemType}" }
                ) { index, item ->
                    BookmarkItemCard(
                        bookmark = item,
                        onClick = {
                            when (item.itemType) {
                                "EMPLOYER" -> onNavigateToEmployer(item.id)
                                "CANDIDATE" -> onNavigateToCandidate(item.id)
                                else -> {
                                    InterstitialAdHelper.onJobDetailOpened(activity) {
                                        onNavigateToJob(item.id)
                                    }
                                }
                            }
                        },
                        onRemove = { viewModel.removeBookmark(item.id, item.itemType) }
                    )

                    // General List Native Ad: Insert native advanced ad at every 5th position
                    if ((index + 1) % 5 == 0) {
                        AdMobNativeAdView(
                            adUnitId = AdMobConfig.nativeListDetailAdUnitId,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarkItemCard(
    bookmark: BookmarkEntity,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bookmark_item_${bookmark.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Optional thumbnail or default type icon
            val cleanImageUrl = remember(bookmark.imageUrl) {
                com.tnblogspud.com.data.api.WpParserUtils.sanitizeImageUrl(bookmark.imageUrl)
            }
            var imageLoadFailed by remember(cleanImageUrl) { mutableStateOf(false) }

            if (!cleanImageUrl.isNullOrBlank() && !imageLoadFailed) {
                AsyncImage(
                    model = cleanImageUrl,
                    contentDescription = bookmark.title,
                    onError = { imageLoadFailed = true },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(0.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(0.dp))
                        .background(
                            when (bookmark.itemType) {
                                "EMPLOYER" -> MaterialTheme.colorScheme.primaryContainer
                                "CANDIDATE" -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (bookmark.itemType) {
                            "EMPLOYER" -> Icons.Filled.Business
                            "CANDIDATE" -> Icons.Filled.Badge
                            else -> Icons.Filled.Work
                        },
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = when (bookmark.itemType) {
                            "EMPLOYER" -> MaterialTheme.colorScheme.onPrimaryContainer
                            "CANDIDATE" -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                // Type badge & Subtitle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = when (bookmark.itemType) {
                                    "EMPLOYER" -> MaterialTheme.colorScheme.primaryContainer
                                    "CANDIDATE" -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(0.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = bookmark.itemType,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = when (bookmark.itemType) {
                                "EMPLOYER" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "CANDIDATE" -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }

                    if (bookmark.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = bookmark.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = bookmark.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (bookmark.location.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = bookmark.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_bookmark_${bookmark.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove bookmark",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
