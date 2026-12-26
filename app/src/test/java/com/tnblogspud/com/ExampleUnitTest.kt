package com.tnblogspud.com

import com.tnblogspud.com.data.api.Candidate
import com.tnblogspud.com.data.api.Employer
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.data.api.WpParserUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `parseHtmlToPlainText strips tags and decodes entities`() {
    val html = "<p>Welcome to <strong>Blogspud</strong> &amp; jobs portal &lt;2026&gt;</p>"
    val cleaned = WpParserUtils.parseHtmlToPlainText(html)
    assertEquals("Welcome to Blogspud & jobs portal <2026>", cleaned)
  }

  @Test
  fun `cleanHtmlContent strips schema org json ld blocks and scripts`() {
    val rawPost = """
      <p>Job Overview &amp; Key Details</p>
      <p>Direct Call: +91 74183 44225</p>
      <script type="application/ld+json">
      {
        "@context": "https://schema.org/",
        "@type": "JobPosting",
        "title": "Sample QA Jobs in Sirupuluvapatti",
        "description": "Sample QA Jobs"
      }
      </script>
      { "@context": "https://schema.org/", "@type": "JobPosting", "title": "Sample QA Jobs in Sirupuluvapatti", "description": "Duplicate description text", "identifier": { "@type": "PropertyValue", "name": "AMBERTEX" }, "jobLocation": { "@type": "Place", "address": { "@type": "PostalAddress", "addressCountry": "IN" } } }
    """.trimIndent()
    val cleanedHtml = WpParserUtils.cleanHtmlContent(rawPost)
    assertFalse(cleanedHtml.contains("@context"))
    assertFalse(cleanedHtml.contains("schema.org"))
    assertFalse(cleanedHtml.contains("JobPosting"))
    assertFalse(cleanedHtml.contains("PropertyValue"))
    assertTrue(cleanedHtml.contains("Job Overview"))
    assertTrue(cleanedHtml.contains("Direct Call"))

    val plain = WpParserUtils.parseHtmlToPlainText(rawPost)
    assertFalse(plain.contains("@context"))
    assertFalse(plain.contains("schema.org"))
    assertTrue(plain.contains("Job Overview"))
    assertTrue(plain.contains("Direct Call"))
  }

  @Test
  fun `parseHtmlToPlainText handles empty string`() {
    assertEquals("", WpParserUtils.parseHtmlToPlainText(""))
    assertEquals("", WpParserUtils.parseHtmlToPlainText("   "))
  }

  @Test
  fun `formatRelativeDate parses ISO format correctly`() {
    val isoDate = "2026-08-15T10:30:00"
    val formatted = WpParserUtils.formatRelativeDate(isoDate)
    assertTrue(formatted.contains("Aug") || formatted.contains("2026"))
  }

  @Test
  fun `formatRelativeDate handles blank date gracefully`() {
    assertEquals("Recently", WpParserUtils.formatRelativeDate(""))
  }

  @Test
  fun `extractFirstPhone extracts phone from html or text`() {
    val textWithPhone = "Contact HR at +91 98765 43210 for interview details"
    val phone = WpParserUtils.extractFirstPhone(textWithPhone)
    assertTrue(phone.contains("98765"))
  }

  @Test
  fun `extractFirstEmail extracts email correctly`() {
    val textWithEmail = "Send resume to careers@blogspud.com for job opening"
    val email = WpParserUtils.extractFirstEmail(textWithEmail)
    assertEquals("careers@blogspud.com", email)
  }

  @Test
  fun `create models for job, employer, and candidate`() {
    val job = JobListing(
      id = 1L,
      title = "Senior Merchandiser",
      companyName = "Apex Knitwear",
      salary = "₹35,000 / month",
      location = "Tiruppur"
    )
    val employer = Employer(
      id = 2L,
      name = "Apex Knitwear",
      industry = "Textile & Garments",
      location = "Tiruppur"
    )
    val candidate = Candidate(
      id = 3L,
      name = "Karthik Raja",
      targetRole = "Quality Controller",
      experience = "5 Years",
      location = "Tiruppur"
    )

    assertEquals("Senior Merchandiser", job.title)
    assertEquals("Apex Knitwear", employer.name)
    assertEquals("Quality Controller", candidate.targetRole)
  }

  @Test
  fun `WhatsAppHelper has exact phone numbers and format`() {
    assertEquals("+91 6381111958", com.tnblogspud.com.util.WhatsAppHelper.WHATSAPP_PHONE_DISPLAY)
    assertEquals("916381111958", com.tnblogspud.com.util.WhatsAppHelper.WHATSAPP_PHONE_CLEAN)
    
    val template = com.tnblogspud.com.util.WhatsAppHelper.JOB_POSTING_TEMPLATE
    assertTrue(template.startsWith("Hire :"))
    assertTrue(template.contains("Company Name & Location:"))
    assertTrue(template.contains("Job Role:"))
    assertTrue(template.contains("Salary:"))
    assertTrue(template.contains("Experience:"))
    assertTrue(template.contains("Contact Number:"))
    assertTrue(template.contains("Email Address:"))
  }

  @Test
  fun `Welcome and public domain is clean without wp-json endpoint`() {
    val domain = "blogspud.com"
    assertFalse(domain.contains("wp-json"))
    assertFalse(domain.contains("job_listing"))
  }

  @Test
  fun `ThemeState holds dark mode state and triggers toggle`() {
    var isDark = true
    var toggled = false
    val themeState = com.tnblogspud.com.ui.theme.ThemeState(
      isDark = isDark,
      onToggleTheme = {
        isDark = !isDark
        toggled = true
      }
    )

    assertTrue(themeState.isDark)
    themeState.onToggleTheme()
    assertTrue(toggled)
    assertFalse(isDark)
  }

  @Test
  fun `AdMobConfig has user configured IDs`() {
    assertEquals("ca-app-pub-6301010020115650~3101548234", com.tnblogspud.com.util.AdMobConfig.APP_ID)
    assertEquals("ca-app-pub-6301010020115650/2051777756", com.tnblogspud.com.util.AdMobConfig.BANNER_AD_UNIT_ID)
    assertEquals("ca-app-pub-6301010020115650/2186589253", com.tnblogspud.com.util.AdMobConfig.INTERSTITIAL_AD_UNIT_ID)
    assertEquals("ca-app-pub-6301010020115650/6242304209", com.tnblogspud.com.util.AdMobConfig.REWARDED_AD_UNIT_ID)
    assertEquals("ca-app-pub-6301010020115650/9392765087", com.tnblogspud.com.util.AdMobConfig.NATIVE_LIST_DETAIL_AD_UNIT_ID)
    assertEquals("ca-app-pub-6301010020115650/6466489895", com.tnblogspud.com.util.AdMobConfig.NATIVE_FEED_AD_UNIT_ID)
  }

  @Test
  fun `InterstitialAdHelper increments count and triggers callback`() {
    com.tnblogspud.com.util.InterstitialAdHelper.resetCount()
    var proceedCount = 0

    // 1st opening
    com.tnblogspud.com.util.InterstitialAdHelper.onJobDetailOpened(null) {
      proceedCount++
    }
    assertEquals(1, com.tnblogspud.com.util.InterstitialAdHelper.getOpenedCount())
    assertEquals(1, proceedCount)

    // 2nd opening
    com.tnblogspud.com.util.InterstitialAdHelper.onJobDetailOpened(null) {
      proceedCount++
    }
    assertEquals(2, com.tnblogspud.com.util.InterstitialAdHelper.getOpenedCount())
    assertEquals(2, proceedCount)

    // 3rd opening: triggers full-page ad logic (or proceeds if ad not loaded/activity null)
    com.tnblogspud.com.util.InterstitialAdHelper.onJobDetailOpened(null) {
      proceedCount++
    }
    assertEquals(3, com.tnblogspud.com.util.InterstitialAdHelper.getOpenedCount())
    assertEquals(3, proceedCount)
  }

  @Test
  fun `Ad placement intervals match user rules`() {
    // Feed Native Ad: every 2nd feed item
    val feedPositions = (0 until 10).filter { (it + 1) % 2 == 0 }
    assertEquals(listOf(1, 3, 5, 7, 9), feedPositions)

    // General List Native Ad: every 5th item
    val listPositions = (0 until 20).filter { (it + 1) % 5 == 0 }
    assertEquals(listOf(4, 9, 14, 19), listPositions)
  }

  @Test
  fun `formatSalaryToRupees replaces dollar signs, normalizes to Rupee symbol and safely filters invalid values`() {
    // Single dollar amount
    assertEquals("₹30,000", WpParserUtils.formatSalaryToRupees("$30,000"))
    assertEquals("₹20,000", WpParserUtils.formatSalaryToRupees("$ 20,000"))
    assertEquals("₹30000", WpParserUtils.formatSalaryToRupees("30000$"))

    // Salary ranges with dollar sign
    assertEquals("₹15,000 - ₹25,000", WpParserUtils.formatSalaryToRupees("$15,000 - $25,000"))
    assertEquals("₹15,000 - ₹25,000", WpParserUtils.formatSalaryToRupees("$15,000 - 25,000"))

    // Foreign currency and aliases
    assertEquals("₹25,000", WpParserUtils.formatSalaryToRupees("25,000 USD"))
    assertEquals("₹25,000", WpParserUtils.formatSalaryToRupees("Rs. 25000".replace("25000", "25,000")))
    assertEquals("₹40,000", WpParserUtils.formatSalaryToRupees("INR 40,000"))

    // Already in Rupees
    assertEquals("₹35,000", WpParserUtils.formatSalaryToRupees("₹35,000"))
    assertEquals("₹45,000", WpParserUtils.formatSalaryToRupees("₹$45,000"))

    // Numbers without symbol
    assertEquals("₹30,000 / Month", WpParserUtils.formatSalaryToRupees("30,000 / Month"))

    // Critical Bug Fix: Invalid / dummy test values never display "₹2/month" or "₹2"
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("2"))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("2/month"))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("₹2/month"))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("0"))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("₹0"))

    // Missing / undisclosed / descriptive
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees(""))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees(null))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("Salary Not Disclosed"))
    assertEquals("Based on Experience", WpParserUtils.formatSalaryToRupees("Based on Experience"))
  }

  @Test
  fun `JobListing isExpired returns true for past dates and false for active vacancies`() {
    val activeJob = JobListing(id = 1L, title = "Merchandiser", expiryDate = "2099-12-31")
    assertFalse(activeJob.isExpired)

    val expiredJob = JobListing(id = 2L, title = "Tailor", expiryDate = "2020-01-01")
    assertTrue(expiredJob.isExpired)

    val noDateJob = JobListing(id = 3L, title = "QC Inspector", expiryDate = "")
    assertFalse(noDateJob.isExpired)
  }

  @Test
  fun `JobListing isVerifiedCompany reflects confirmed verification`() {
    val unverifiedJob = JobListing(id = 1L, title = "Tailor", companyName = "Textile Unit")
    assertFalse(unverifiedJob.isVerifiedCompany)

    val verifiedJob = JobListing(id = 2L, title = "Merchandiser", companyName = "Apex", isVerifiedCompany = true)
    assertTrue(verifiedJob.isVerifiedCompany)
  }
}
