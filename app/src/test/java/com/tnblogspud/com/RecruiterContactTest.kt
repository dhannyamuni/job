package com.tnblogspud.com

import com.tnblogspud.com.data.api.Employer
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.util.RecruiterContactHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecruiterContactTest {

    @Test
    fun testDirectJobRecruiterPhoneHasPriority() {
        val job = JobListing(
            id = 101L,
            title = "Senior Merchandiser",
            companyName = "Tiruppur Knits",
            contactPhone = "+91 98421 11223",
            employerId = "emp_55"
        )
        val employers = listOf(
            Employer(id = 55L, name = "Tiruppur Knits", phone = "+91 99999 88888")
        )

        val resolvedPhone = RecruiterContactHelper.getRecruiterPhone(job, employers)
        assertEquals("+91 98421 11223", resolvedPhone)
    }

    @Test
    fun testFallbackToEmployerProfilePhoneWhenJobPhoneBlank() {
        val job = JobListing(
            id = 102L,
            title = "Quality Controller",
            companyName = "Apex Textile Mills",
            contactPhone = "",
            employerId = "77"
        )
        val employers = listOf(
            Employer(id = 77L, name = "Apex Textile Mills", phone = "+91 97890 55443")
        )

        val resolvedPhone = RecruiterContactHelper.getRecruiterPhone(job, employers)
        assertEquals("+91 97890 55443", resolvedPhone)
    }

    @Test
    fun testFallbackToEmployerByNameWhenEmployerIdBlank() {
        val job = JobListing(
            id = 103L,
            title = "Fabric Sourcing Manager",
            companyName = "Cotton World",
            contactPhone = "",
            employerId = ""
        )
        val employers = listOf(
            Employer(id = 88L, name = "Cotton World", phone = "94433 22110")
        )

        val resolvedPhone = RecruiterContactHelper.getRecruiterPhone(job, employers)
        assertEquals("94433 22110", resolvedPhone)
    }

    @Test
    fun testRecruiterUnavailableWhenNoPhoneExists() {
        val job = JobListing(
            id = 104L,
            title = "Pattern Master",
            companyName = "Unknown Garments",
            contactPhone = "",
            employerId = ""
        )

        val resolvedPhone = RecruiterContactHelper.getRecruiterPhone(job, emptyList())
        assertNull(resolvedPhone)
        assertEquals("Recruiter contact number is currently unavailable.", RecruiterContactHelper.RECRUITER_UNAVAILABLE_MESSAGE)
    }

    @Test
    fun testInternationalWhatsAppNumberFormatting() {
        // 1. With leading +91
        assertEquals("919842111223", RecruiterContactHelper.formatToInternationalWhatsAppNumber("+91 98421 11223"))

        // 2. 10 digits without country code (standard Indian mobile)
        assertEquals("919842111223", RecruiterContactHelper.formatToInternationalWhatsAppNumber("98421 11223"))

        // 3. 11 digits with leading 0
        assertEquals("919842111223", RecruiterContactHelper.formatToInternationalWhatsAppNumber("098421 11223"))

        // 4. 12 digits starting with 91
        assertEquals("919842111223", RecruiterContactHelper.formatToInternationalWhatsAppNumber("919842111223"))

        // 5. With dashes and spaces
        assertEquals("919842111223", RecruiterContactHelper.formatToInternationalWhatsAppNumber("98421-11223"))

        // 6. Invalid / too short phone numbers
        assertNull(RecruiterContactHelper.formatToInternationalWhatsAppNumber("12345"))
        assertNull(RecruiterContactHelper.formatToInternationalWhatsAppNumber(""))
        assertNull(RecruiterContactHelper.formatToInternationalWhatsAppNumber(null))
    }

    @Test
    fun testWhatsAppUrlGeneration() {
        val recruiterPhone = "+91 98421 11223"
        val message = "Hello Tiruppur Knits, I have submitted my application for 'Senior Merchandiser'."

        val url = RecruiterContactHelper.buildWhatsAppUrl(recruiterPhone, message)
        assertNotNull(url)
        assertTrue(url!!.startsWith("https://api.whatsapp.com/send?phone=919842111223&text="))
        assertTrue(url.contains("Senior%20Merchandiser") || url.contains("Senior+Merchandiser") || url.contains("Senior"))

        // Ensure invalid phone does not generate URL
        assertNull(RecruiterContactHelper.buildWhatsAppUrl(null, message))
        assertNull(RecruiterContactHelper.buildWhatsAppUrl("", message))
        assertNull(RecruiterContactHelper.buildWhatsAppUrl("123", message))
    }

    @Test
    fun testIncorrectNumberNeverAppearsAsFallback() {
        val job = JobListing(
            id = 105L,
            title = "Cutting Master",
            companyName = "Fashion Wear",
            contactPhone = ""
        )

        val resolvedPhone = RecruiterContactHelper.getRecruiterPhone(job, emptyList())
        assertFalse(resolvedPhone == "+91 93630 08123")
        assertFalse(resolvedPhone == "919363008123")
        assertNull(resolvedPhone)
    }

    @Test
    fun testCleanPhoneForDialer() {
        assertEquals("+919842111223", RecruiterContactHelper.cleanPhoneForDialer("+91 98421-11223"))
        assertEquals("9842111223", RecruiterContactHelper.cleanPhoneForDialer("98421 11223"))
        assertNull(RecruiterContactHelper.cleanPhoneForDialer(""))
        assertNull(RecruiterContactHelper.cleanPhoneForDialer(null))
    }
}
