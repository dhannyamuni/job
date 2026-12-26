package com.tnblogspud.com

import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.data.api.WpParserUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobDetailsButtonsTest {

    @Test
    fun testJobWithBothPhoneAndApplyUrl_bothEnabled() {
        val job = JobListing(
            id = 101,
            title = "Sales Co-Ordinator / PRO Executive Jobs in Tiruppur",
            companyName = "Cosma Cutting Solutions Pvt. Ltd.",
            contactPhone = "+91 90360 55013",
            applyOnlineUrl = "https://blogspud.com/apply/101",
            link = "https://blogspud.com/job/sales-co-ordinator/"
        )

        assertTrue("Call HR should be enabled when valid phone is present", job.hasValidPhone)
        assertTrue("Apply Online should be enabled when valid apply URL is present", job.hasValidApplyUrl)
        assertEquals("https://blogspud.com/apply/101", job.effectiveApplyUrl)
    }

    @Test
    fun testJobWithoutPhone_callHRDisabled() {
        val job = JobListing(
            id = 102,
            title = "Software Engineer",
            contactPhone = "",
            applyOnlineUrl = "https://example.com/careers"
        )

        assertFalse("Call HR should be disabled/hidden when phone is empty", job.hasValidPhone)
        assertTrue("Apply Online should be enabled", job.hasValidApplyUrl)
    }

    @Test
    fun testJobWithoutApplyUrl_applyOnlineDisabled() {
        val job = JobListing(
            id = 103,
            title = "Accountant",
            contactPhone = "9876543210",
            applyOnlineUrl = "",
            applyUrlOrEmail = ""
        )

        assertTrue("Call HR should be enabled", job.hasValidPhone)
        assertFalse("Apply Online should be disabled/hidden when apply URL is empty", job.hasValidApplyUrl)
    }

    @Test
    fun testJobWithEmailAsApplyUrl_hasValidApplyUrlIsFalse() {
        val job = JobListing(
            id = 104,
            title = "Marketing Executive",
            contactPhone = "9876543210",
            applyOnlineUrl = "hr@example.com",
            applyUrlOrEmail = "hr@example.com"
        )

        assertFalse("Email should not be considered valid apply online URL", job.hasValidApplyUrl)
        assertEquals("", job.effectiveApplyUrl)
    }

    @Test
    fun testJobWithInvalidUrl_hasValidApplyUrlIsFalse() {
        val job = JobListing(
            id = 105,
            title = "Clerk",
            contactPhone = "9876543210",
            applyOnlineUrl = "not a valid url",
            applyUrlOrEmail = "invalid"
        )

        assertFalse("Non HTTP/HTTPS string should be invalid", job.hasValidApplyUrl)
        assertEquals("", job.effectiveApplyUrl)
    }

    @Test
    fun testExtractApplyOnlineUrl_withEmail_fallsBackToJobPageUrl() {
        val url = WpParserUtils.extractApplyOnlineUrl(
            directCandidates = listOf("recruiter@company.com"),
            meta = mapOf("apply_online" to "recruiter@company.com"),
            metas = null,
            contentHtml = null,
            jobPageUrl = "https://blogspud.com/job/senior-developer/"
        )

        assertEquals("https://blogspud.com/job/senior-developer/", url)
    }

    @Test
    fun testExtractApplyOnlineUrl_fromDirectField() {
        val url = WpParserUtils.extractApplyOnlineUrl(
            directCandidates = listOf(null, "https://company.com/apply-now"),
            meta = null,
            metas = null,
            contentHtml = null
        )
        assertEquals("https://company.com/apply-now", url)
    }

    @Test
    fun testExtractApplyOnlineUrl_fromMetaDictionary() {
        val meta = mapOf<String, Any?>("apply_online" to "https://jobs.example.com/form")
        val url = WpParserUtils.extractApplyOnlineUrl(
            directCandidates = emptyList(),
            meta = meta,
            metas = null,
            contentHtml = null
        )
        assertEquals("https://jobs.example.com/form", url)
    }

    @Test
    fun testExtractApplyOnlineUrl_fromHtmlAnchor() {
        val html = """
            <p>We are hiring! Please submit your resume.</p>
            <p><a class="btn" href="https://portal.jobs.com/apply/form">Click here to Apply Online</a></p>
        """.trimIndent()
        val url = WpParserUtils.extractApplyOnlineUrl(
            directCandidates = emptyList(),
            meta = emptyMap(),
            metas = emptyMap(),
            contentHtml = html
        )
        assertEquals("https://portal.jobs.com/apply/form", url)
    }

    @Test
    fun testApplicantProfile_modelData() {
        val profile = com.tnblogspud.com.ui.ApplicantProfile(
            fullName = "Rani Kumar",
            email = "selvarani0216@gmail.com",
            phone = "9876543210",
            experience = "3 Years Experience",
            resumeUrl = "https://drive.google.com/resume.pdf"
        )
        assertEquals("Rani Kumar", profile.fullName)
        assertEquals("selvarani0216@gmail.com", profile.email)
        assertEquals("9876543210", profile.phone)
        assertEquals("3 Years Experience", profile.experience)
        assertEquals("https://drive.google.com/resume.pdf", profile.resumeUrl)
    }

    @Test
    fun testJobApplicationState_defaults() {
        val state = com.tnblogspud.com.ui.JobApplicationState()
        assertFalse(state.isSubmitting)
        assertFalse(state.isSuccess)
        assertEquals(null, state.errorMessage)
        assertEquals(null, state.submittedJobId)
    }
}
