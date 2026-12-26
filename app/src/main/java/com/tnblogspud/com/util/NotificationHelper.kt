package com.tnblogspud.com.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tnblogspud.com.MainActivity
import com.tnblogspud.com.R

object NotificationHelper {

    const val CHANNEL_ID_JOB_ALERTS = "blogspud_job_alerts_channel"
    const val CHANNEL_ID_APPLICATIONS = "blogspud_applications_channel"
    const val CHANNEL_ID_EMPLOYERS = "blogspud_employers_channel"
    const val CHANNEL_ID_ANNOUNCEMENTS = "blogspud_announcements_channel"

    const val EXTRA_ROUTE = "extra_route"
    const val EXTRA_JOB_ID = "extra_job_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    /**
     * Creates all notification channels required by the app.
     * Safe to call on every app launch.
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val jobAlertsChannel = NotificationChannel(
                CHANNEL_ID_JOB_ALERTS,
                "New Job Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time alerts for new job postings matching your profile and location"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
            }

            val applicationsChannel = NotificationChannel(
                CHANNEL_ID_APPLICATIONS,
                "Application Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for application status changes, employer views, and interview calls"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
            }

            val employersChannel = NotificationChannel(
                CHANNEL_ID_EMPLOYERS,
                "Employer Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for employers when new candidates submit applications"
                enableVibration(true)
                setShowBadge(true)
            }

            val announcementsChannel = NotificationChannel(
                CHANNEL_ID_ANNOUNCEMENTS,
                "General Announcements",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Important portal notices, textile job updates, and career announcements"
                setShowBadge(true)
            }

            notificationManager.createNotificationChannels(
                listOf(jobAlertsChannel, applicationsChannel, employersChannel, announcementsChannel)
            )
        }
    }

    /**
     * Displays a system notification if notification permission is granted.
     */
    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        category: String = "JobAlert",
        relatedJobId: Long? = null,
        targetRoute: String? = null
    ) {
        // Verify POST_NOTIFICATIONS permission on Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                android.util.Log.w("NotificationHelper", "POST_NOTIFICATIONS permission not granted. Skipping notification display.")
                return
            }
        }

        val channelId = when (category) {
            "Application" -> CHANNEL_ID_APPLICATIONS
            "Employer" -> CHANNEL_ID_EMPLOYERS
            "General" -> CHANNEL_ID_ANNOUNCEMENTS
            else -> CHANNEL_ID_JOB_ALERTS
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            val route = targetRoute ?: when {
                relatedJobId != null && relatedJobId > 0 -> "job_detail/$relatedJobId"
                category == "Application" -> "my_activity_tab"
                else -> "notifications"
            }
            putExtra(EXTRA_ROUTE, route)
            if (relatedJobId != null) {
                putExtra(EXTRA_JOB_ID, relatedJobId)
            }
            putExtra(EXTRA_NOTIFICATION_ID, notificationId.toString())
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        // Add action button to open specific job or activity
        if (relatedJobId != null && relatedJobId > 0) {
            builder.addAction(
                R.mipmap.ic_launcher,
                "View Job",
                pendingIntent
            )
        } else if (category == "Application") {
            builder.addAction(
                R.mipmap.ic_launcher,
                "View Applications",
                pendingIntent
            )
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            android.util.Log.e("NotificationHelper", "Failed to display notification due to SecurityException", e)
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "Failed to display notification", e)
        }
    }

    fun formatRelativeTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        if (diff < 0) return "Just now"

        val seconds = diff / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24

        return when {
            seconds < 60 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7 -> "${days}d ago"
            else -> {
                val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
                sdf.format(java.util.Date(timestamp))
            }
        }
    }
}
