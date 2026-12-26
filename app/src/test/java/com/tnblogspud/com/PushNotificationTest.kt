package com.tnblogspud.com

import com.tnblogspud.com.data.db.NotificationEntity
import com.tnblogspud.com.ui.JobNotification
import com.tnblogspud.com.ui.SettingsState
import com.tnblogspud.com.util.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushNotificationTest {

    @Test
    fun testNotificationHelperChannelConstants() {
        assertEquals("blogspud_job_alerts_channel", NotificationHelper.CHANNEL_ID_JOB_ALERTS)
        assertEquals("blogspud_applications_channel", NotificationHelper.CHANNEL_ID_APPLICATIONS)
        assertEquals("blogspud_employers_channel", NotificationHelper.CHANNEL_ID_EMPLOYERS)
        assertEquals("blogspud_announcements_channel", NotificationHelper.CHANNEL_ID_ANNOUNCEMENTS)
        assertEquals("extra_route", NotificationHelper.EXTRA_ROUTE)
        assertEquals("extra_job_id", NotificationHelper.EXTRA_JOB_ID)
    }

    @Test
    fun testNotificationHelperFormatRelativeTime() {
        val now = System.currentTimeMillis()
        assertEquals("Just now", NotificationHelper.formatRelativeTime(now - 1000L))
        assertEquals("5m ago", NotificationHelper.formatRelativeTime(now - 5 * 60 * 1000L))
        assertEquals("2h ago", NotificationHelper.formatRelativeTime(now - 2 * 3600 * 1000L))
        assertEquals("Yesterday", NotificationHelper.formatRelativeTime(now - 24 * 3600 * 1000L))
    }

    @Test
    fun testNotificationEntityCreation() {
        val notif = NotificationEntity(
            id = "notif_tiruppur_qc_001",
            title = "📢 New Jobs in Tiruppur!",
            message = "Quality Controller jobs are now available. Check job details and apply on BlogSpud Jobs.",
            timestamp = System.currentTimeMillis(),
            formattedTime = "Just now",
            isRead = false,
            category = "JobAlert",
            relatedJobId = 137L,
            location = "Tiruppur",
            companyName = "Apex Garments"
        )

        assertEquals("notif_tiruppur_qc_001", notif.id)
        assertEquals("📢 New Jobs in Tiruppur!", notif.title)
        assertEquals("JobAlert", notif.category)
        assertEquals(137L, notif.relatedJobId)
        assertEquals("Tiruppur", notif.location)
        assertFalse(notif.isRead)
    }

    @Test
    fun testSettingsStateNotificationDefaults() {
        val settings = SettingsState()
        assertTrue(settings.pushNotificationsEnabled)
        assertTrue(settings.newJobAlertsEnabled)
        assertTrue(settings.applicationStatusAlertsEnabled)
        assertTrue(settings.employerAlertsEnabled)
        assertTrue(settings.generalAnnouncementsEnabled)
        assertTrue(settings.whatsappJobAlertsEnabled)
        assertTrue(settings.dailyJobDigest)
    }

    @Test
    fun testLocationPreferencesFiltering() {
        val preferredLocations = setOf("Tiruppur", "Coimbatore")
        val jobLocationTiruppur = "Tiruppur, Tamil Nadu"
        val jobLocationMadurai = "Madurai"

        val matchesTiruppur = preferredLocations.any { pref ->
            jobLocationTiruppur.contains(pref, ignoreCase = true)
        }
        val matchesMadurai = preferredLocations.any { pref ->
            jobLocationMadurai.contains(pref, ignoreCase = true)
        }

        assertTrue(matchesTiruppur)
        assertFalse(matchesMadurai)
    }

    @Test
    fun testJobNotificationMapping() {
        val entity = NotificationEntity(
            id = "test_app_1",
            title = "Application Submitted: Senior Merchandiser",
            message = "Your application has been received by Tex Exports.",
            timestamp = 1700000000000L,
            formattedTime = "10 mins ago",
            isRead = false,
            category = "Application",
            relatedJobId = 555L,
            companyName = "Tex Exports",
            location = "Tiruppur"
        )

        val uiModel = JobNotification(
            id = entity.id,
            title = entity.title,
            message = entity.message,
            timestamp = entity.formattedTime,
            isRead = entity.isRead,
            category = entity.category,
            relatedJobId = entity.relatedJobId,
            rawTimestamp = entity.timestamp,
            location = entity.location,
            companyName = entity.companyName
        )

        assertEquals(entity.id, uiModel.id)
        assertEquals(entity.title, uiModel.title)
        assertEquals(entity.category, uiModel.category)
        assertEquals(555L, uiModel.relatedJobId)
        assertFalse(uiModel.isRead)
    }
}
