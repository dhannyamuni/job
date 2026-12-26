package com.tnblogspud.com.service

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tnblogspud.com.BuildConfig
import com.tnblogspud.com.data.db.AppDatabase
import com.tnblogspud.com.data.db.NotificationEntity
import com.tnblogspud.com.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BlogspudFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val TAG = "BlogspudFCM"
        const val PREF_FCM_TOKEN = "pref_fcm_token"
        const val PREF_PUSH_NOTIFS = "pref_push_notifs"
        const val PREF_NOTIF_NEW_JOBS = "pref_notif_new_jobs"
        const val PREF_NOTIF_APPLICATIONS = "pref_notif_applications"
        const val PREF_NOTIF_EMPLOYER = "pref_notif_employer"
        const val PREF_NOTIF_ANNOUNCEMENTS = "pref_notif_announcements"
        const val PREF_PREFERRED_LOCATIONS = "pref_preferred_locations"
        const val PREF_PREFERRED_CATEGORIES = "pref_preferred_categories"

        /**
         * Subscribe to default topics for all users based on active preferences
         */
        fun subscribeToTopics(context: Context) {
            try {
                val prefs = context.getSharedPreferences("blogspud_prefs", Context.MODE_PRIVATE)
                val token = prefs.getString(PREF_FCM_TOKEN, null)
                // If there is no registered FCM token yet, do not attempt topic sync to prevent hard failure exceptions
                if (token.isNullOrBlank()) {
                    Log.d(TAG, "No FCM registration token available yet; deferring topic subscriptions.")
                    return
                }

                val pushEnabled = prefs.getBoolean(PREF_PUSH_NOTIFS, true)
                val jobAlertsEnabled = prefs.getBoolean(PREF_NOTIF_NEW_JOBS, true)

                if (pushEnabled) {
                    FirebaseMessaging.getInstance().subscribeToTopic("all_announcements")
                    if (jobAlertsEnabled) {
                        FirebaseMessaging.getInstance().subscribeToTopic("all_job_alerts")
                    } else {
                        FirebaseMessaging.getInstance().unsubscribeFromTopic("all_job_alerts")
                    }
                } else {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic("all_job_alerts")
                    FirebaseMessaging.getInstance().unsubscribeFromTopic("all_announcements")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error updating topic subscriptions: ${e.message}")
            }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Firebase FCM Device Token refreshed (${token.length} chars)")
        }
        val prefs = getSharedPreferences("blogspud_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(PREF_FCM_TOKEN, token).apply()

        // Sync token to default topics
        subscribeToTopics(applicationContext)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        val prefs = getSharedPreferences("blogspud_prefs", Context.MODE_PRIVATE)
        val pushEnabled = prefs.getBoolean(PREF_PUSH_NOTIFS, true)

        // Parse notification data
        val data = remoteMessage.data
        val notification = remoteMessage.notification

        val title = notification?.title
            ?: data["title"]
            ?: "📢 BlogSpud Job Alert"

        val body = notification?.body
            ?: data["message"]
            ?: data["body"]
            ?: "New textile and apparel opportunities are available on BlogSpud."

        val category = data["category"] ?: "JobAlert"
        val jobId = data["job_id"]?.toLongOrNull() ?: data["jobId"]?.toLongOrNull()
        val notifId = data["id"] ?: "fcm_${System.currentTimeMillis()}"
        val location = data["location"]
        val companyName = data["company_name"] ?: data["company"]
        val rawDeepLinkUrl = (data["url"] ?: data["deep_link"])?.trim()
        val deepLinkUrl = rawDeepLinkUrl?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }
        val applicationStatus = data["status"]

        // 1. Check user preferences per category
        val jobAlertsEnabled = prefs.getBoolean(PREF_NOTIF_NEW_JOBS, true)
        val applicationAlertsEnabled = prefs.getBoolean(PREF_NOTIF_APPLICATIONS, true)
        val employerAlertsEnabled = prefs.getBoolean(PREF_NOTIF_EMPLOYER, true)
        val announcementsEnabled = prefs.getBoolean(PREF_NOTIF_ANNOUNCEMENTS, true)

        val shouldDisplayForCategory = when (category) {
            "JobAlert" -> jobAlertsEnabled
            "Application" -> applicationAlertsEnabled
            "Employer" -> employerAlertsEnabled
            "General" -> announcementsEnabled
            else -> true
        }

        // 2. Check location filter if user specified preferred locations
        val preferredLocations = prefs.getStringSet(PREF_PREFERRED_LOCATIONS, emptySet()) ?: emptySet()
        val locationMatches = if (preferredLocations.isNotEmpty() && !location.isNullOrBlank()) {
            preferredLocations.any { prefLoc ->
                location.contains(prefLoc, ignoreCase = true) || prefLoc.contains(location, ignoreCase = true)
            }
        } else {
            true // No location filter set, allow all
        }

        val shouldNotifySystem = pushEnabled && shouldDisplayForCategory && locationMatches

        serviceScope.launch {
            try {
                val db = AppDatabase.getDatabase(applicationContext)
                val dao = db.notificationDao()

                // Check duplicate
                val isDuplicate = if (jobId != null && category == "JobAlert") {
                    dao.notificationExistsForJob(jobId, category)
                } else {
                    dao.notificationExists(notifId)
                }

                if (isDuplicate) {
                    Log.d(TAG, "Notification $notifId for job $jobId already exists in database. Skipping duplicate.")
                    return@launch
                }

                val timestamp = System.currentTimeMillis()
                val entity = NotificationEntity(
                    id = notifId,
                    title = title,
                    message = body,
                    timestamp = timestamp,
                    formattedTime = NotificationHelper.formatRelativeTime(timestamp),
                    isRead = false,
                    category = category,
                    relatedJobId = jobId,
                    relatedApplicationId = data["application_id"],
                    deepLinkUrl = deepLinkUrl,
                    location = location,
                    companyName = companyName
                )

                // Persist notification in Room database so history is retained
                dao.insertNotification(entity)

                // Display system notification
                if (shouldNotifySystem) {
                    val numericId = (notifId.hashCode() and 0x7FFFFFFF)
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = numericId,
                        title = title,
                        message = body,
                        category = category,
                        relatedJobId = jobId
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing and saving incoming FCM message", e)
            }
        }
    }
}
