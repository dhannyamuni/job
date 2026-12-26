package com.tnblogspud.com

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.tnblogspud.com.data.api.JobListing
import com.tnblogspud.com.ui.components.JobListingCard
import com.tnblogspud.com.ui.theme.BlogspudTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val sampleJob = JobListing(
      id = 101L,
      title = "Senior Merchandiser - Knitwear Exports",
      companyName = "Apex Garments India",
      location = "Tiruppur, Tamil Nadu",
      salary = "₹45,000 / Month",
      jobType = "Full Time",
      experience = "5+ Years",
      datePosted = "Today",
      link = "https://blogspud.com/job/senior-merchandiser"
    )
    composeTestRule.setContent {
      BlogspudTheme {
        JobListingCard(
          job = sampleJob,
          isBookmarked = false,
          onBookmarkToggle = {},
          onClick = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
