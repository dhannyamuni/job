package com.tnblogspud.com.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.JobNotification
import com.tnblogspud.com.ui.components.AdMobBannerView
import com.tnblogspud.com.ui.components.AppHeader
import com.tnblogspud.com.ui.theme.WhatsAppGreen
import com.tnblogspud.com.util.AdMobConfig

@Composable
fun NotificationsScreen(
    viewModel: BlogspudViewModel,
    onBackClick: () -> Unit,
    onNavigateToJob: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val notifications by viewModel.notifications.collectAsState()
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Job Alerts", "Applications", "Employer", "WhatsApp", "Announcements")
    val filteredNotifications = remember(notifications, selectedCategory) {
        when (selectedCategory) {
            "All" -> notifications
            "Job Alerts" -> notifications.filter { it.category.equals("JobAlert", ignoreCase = true) || it.category.equals("Alert", ignoreCase = true) }
            "Applications" -> notifications.filter { it.category.equals("Application", ignoreCase = true) }
            "Employer" -> notifications.filter { it.category.equals("Employer", ignoreCase = true) }
            "WhatsApp" -> notifications.filter { it.category.equals("WhatsApp", ignoreCase = true) }
            "Announcements" -> notifications.filter { it.category.equals("General", ignoreCase = true) || it.category.equals("Announcement", ignoreCase = true) }
            else -> notifications
        }
    }

    val unreadCount = remember(notifications) {
        notifications.count { !it.isRead }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppHeader(
            title = "NOTIFICATION CENTER",
            subtitle = if (unreadCount > 0) "$unreadCount Unread • Push Alerts Active" else "All Caught Up • FCM Active",
            onBackClick = onBackClick,
            showJobsBadge = true,
            badgeText = "ALERTS",
            showLogo = false,
            actions = {
                // Quick Test Push Notification button
                IconButton(
                    onClick = { viewModel.sendTestPushNotification("job_alert") },
                    modifier = Modifier.testTag("btn_test_notification")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddAlert,
                        contentDescription = "Trigger test alert",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (notifications.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.markAllNotificationsAsRead() },
                        modifier = Modifier.testTag("btn_mark_all_read")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Mark all as read",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearAllNotifications() },
                        modifier = Modifier.testTag("btn_clear_notifications")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ClearAll,
                            contentDescription = "Clear all",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        // Filter chips row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val isSelected = selectedCategory == cat
                val countForCat = when (cat) {
                    "All" -> notifications.count { !it.isRead }
                    "Job Alerts" -> notifications.count { !it.isRead && (it.category.equals("JobAlert", ignoreCase = true) || it.category.equals("Alert", ignoreCase = true)) }
                    "Applications" -> notifications.count { !it.isRead && it.category.equals("Application", ignoreCase = true) }
                    "Employer" -> notifications.count { !it.isRead && it.category.equals("Employer", ignoreCase = true) }
                    "WhatsApp" -> notifications.count { !it.isRead && it.category.equals("WhatsApp", ignoreCase = true) }
                    "Announcements" -> notifications.count { !it.isRead && (it.category.equals("General", ignoreCase = true) || it.category.equals("Announcement", ignoreCase = true)) }
                    else -> 0
                }

                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = cat },
                    label = {
                        Text(
                            text = if (countForCat > 0) "$cat ($countForCat)" else cat,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("notif_filter_${cat.lowercase().replace(" ", "_")}")
                )
            }
        }

        if (filteredNotifications.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(68.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Notifications in $selectedCategory",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "We will notify you about approved vacancies matching your preferences in Tiruppur and Coimbatore, application status changes, and employer messages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedButton(
                        onClick = { viewModel.sendTestPushNotification("job_alert") },
                        modifier = Modifier.testTag("btn_trigger_sample_alert")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAlert,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trigger Sample Job Alert")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredNotifications, key = { it.id }) { notif ->
                    NotificationCard(
                        notification = notif,
                        onClick = {
                            viewModel.markNotificationAsRead(notif.id)
                            notif.relatedJobId?.let { onNavigateToJob(it) }
                        },
                        onDeleteClick = {
                            viewModel.deleteNotification(notif.id)
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    AdMobBannerView(
                        adUnitId = AdMobConfig.bannerAdUnitId,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: JobNotification,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notif_item_${notification.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (!notification.isRead)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            else
                MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val catLower = notification.category.lowercase()
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = when {
                    catLower.contains("whatsapp") -> WhatsAppGreen.copy(alpha = 0.15f)
                    catLower.contains("application") -> MaterialTheme.colorScheme.primaryContainer
                    catLower.contains("employer") -> MaterialTheme.colorScheme.tertiaryContainer
                    catLower.contains("general") || catLower.contains("announcement") -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            catLower.contains("whatsapp") -> Icons.Filled.NotificationsActive
                            catLower.contains("application") -> Icons.Filled.AssignmentTurnedIn
                            catLower.contains("employer") -> Icons.Filled.Business
                            catLower.contains("general") || catLower.contains("announcement") -> Icons.Filled.Campaign
                            else -> Icons.Filled.Work
                        },
                        contentDescription = null,
                        tint = when {
                            catLower.contains("whatsapp") -> WhatsAppGreen
                            catLower.contains("application") -> MaterialTheme.colorScheme.primary
                            catLower.contains("employer") -> MaterialTheme.colorScheme.tertiary
                            catLower.contains("general") || catLower.contains("announcement") -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (!notification.isRead) {
                        Surface(
                            modifier = Modifier.size(8.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {}
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("btn_delete_notif_${notification.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!notification.location.isNullOrBlank() || !notification.companyName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!notification.companyName.isNullOrBlank()) {
                            Text(
                                text = notification.companyName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!notification.location.isNullOrBlank()) {
                            Text(
                                text = "• ${notification.location}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.timestamp,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        val displayCat = when {
                            catLower.contains("jobalert") || catLower.contains("alert") -> "JOB ALERT"
                            catLower.contains("application") -> "APPLICATION"
                            catLower.contains("employer") -> "EMPLOYER"
                            catLower.contains("whatsapp") -> "WHATSAPP"
                            else -> "GENERAL"
                        }
                        Text(
                            text = displayCat,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
