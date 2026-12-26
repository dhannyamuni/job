package com.tnblogspud.com.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.ui.theme.LocalThemeState

/**
 * Standardized Global App Header for BLOGSPUD.
 *
 * Structure:
 * [Back Action if present] [B Logo] BLOGSPUD [SECTION BADGE]  ... [Page Actions]
 *                                   [Subtitle/Counter]
 *
 * Used consistently across all primary and secondary screens:
 * - Jobs Screen
 * - Job Details Screen
 * - Candidates Screen
 * - Candidate Details Screen
 * - Employers Screen
 * - Employer Details Screen
 * - Bookmarks / Saved Screen
 */
@Composable
fun AppHeader(
    modifier: Modifier = Modifier,
    title: String = "BLOGSPUD",
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    showJobsBadge: Boolean = onBackClick == null,
    badgeText: String = "JOBS",
    showLogo: Boolean = onBackClick == null,
    logoSize: Dp = 28.dp,
    backButtonTestTag: String = "app_header_back_button",
    showThemeToggle: Boolean = onBackClick == null,
    onThemeToggle: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_app_header"),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onBackClick != null || onMenuClick != null) 6.dp else 12.dp,
                    end = 8.dp,
                    top = 2.dp,
                    bottom = 2.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Optional Navigation Back Button for detail pages
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag(backButtonTestTag)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            } else if (onMenuClick != null) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("app_header_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open Navigation Menu",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }

            // Official BLOGSPUD "B" Emblem Logo (shown on top tabs, hidden on detail screens with back button)
            if (showLogo) {
                BlogspudBrandLogo(
                    size = logoSize,
                    modifier = Modifier.testTag("app_header_b_logo")
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            // Brand / Screen Title + Badge + Subtitle
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = if (onBackClick != null) 16.sp else 16.5.sp,
                            letterSpacing = 0.3.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("app_header_title")
                    )

                    if (showJobsBadge && badgeText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(5.dp))

                        val badgeBg = when (badgeText.uppercase()) {
                            "JOBS", "JOB" -> Color(0xFF00E5FF).copy(alpha = 0.18f)
                            "EMPLOYERS", "EMPLOYER" -> Color(0xFF38BDF8).copy(alpha = 0.18f)
                            "CANDIDATES", "CANDIDATE" -> Color(0xFF818CF8).copy(alpha = 0.18f)
                            "SAVED" -> Color(0xFFFFB300).copy(alpha = 0.18f)
                            else -> MaterialTheme.colorScheme.tertiaryContainer
                        }

                        val badgeTextColor = when (badgeText.uppercase()) {
                            "JOBS", "JOB" -> Color(0xFF00E5FF)
                            "EMPLOYERS", "EMPLOYER" -> Color(0xFF38BDF8)
                            "CANDIDATES", "CANDIDATE" -> Color(0xFFA5B4FC)
                            "SAVED" -> Color(0xFFFFC107)
                            else -> MaterialTheme.colorScheme.onTertiaryContainer
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(0.dp))
                                .background(badgeBg)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("app_header_jobs_badge")
                        ) {
                            Text(
                                text = badgeText.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = badgeTextColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("app_header_subtitle")
                    )
                }
            }

            // Action Controls Area (Theme Toggle + Screen Actions)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Light / Dark Mode Theme Toggle Button for accessibility
                if (showThemeToggle) {
                    val themeState = LocalThemeState.current
                    val effectiveToggle = onThemeToggle ?: themeState?.onToggleTheme
                    val isDark = themeState?.isDark ?: isSystemInDarkTheme()

                    if (effectiveToggle != null) {
                        ThemeToggleIconButton(
                            isDark = isDark,
                            onToggle = effectiveToggle,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }

                // Screen-specific action buttons (Refresh, Share, Bookmark, WhatsApp, etc.)
                if (actions != null) {
                    actions()
                }
            }
        }
    }
}
