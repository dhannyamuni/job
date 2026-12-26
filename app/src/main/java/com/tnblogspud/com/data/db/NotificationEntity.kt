package com.tnblogspud.com.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for persistent local storage of notifications in BlogSpud Jobs.
 * Retains complete notification history across app sessions and restarts.
 */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val formattedTime: String = "",
    val isRead: Boolean = false,
    val category: String = "JobAlert", // "JobAlert", "Application", "WhatsApp", "Employer", "General"
    val relatedJobId: Long? = null,
    val relatedApplicationId: String? = null,
    val deepLinkUrl: String? = null,
    val location: String? = null,
    val companyName: String? = null
)
