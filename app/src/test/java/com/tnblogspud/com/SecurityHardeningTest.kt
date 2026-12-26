package com.tnblogspud.com

import com.tnblogspud.com.data.api.WordPressAuthInterceptor
import com.tnblogspud.com.util.AdMobConfig
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    private fun buildClientWithCapture(
        interceptor: WordPressAuthInterceptor,
        responseCode: Int = 200,
        captured: MutableList<Request>
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                val req = chain.request()
                captured.add(req)
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(responseCode)
                    .message("OK")
                    .body("{}".toResponseBody())
                    .build()
            }
            .build()
    }

    @Test
    fun authInterceptor_attachesHeaderOnlyForHttpsBlogspudHosts() {
        val captured = mutableListOf<Request>()
        val interceptor = WordPressAuthInterceptor("user", "app-pass")
        val client = buildClientWithCapture(interceptor, captured = captured)

        client.newCall(Request.Builder().url("https://blogspud.com/wp-json/wp/v2/job").build()).execute().close()
        client.newCall(Request.Builder().url("https://api.blogspud.com/test").build()).execute().close()
        client.newCall(Request.Builder().url("http://blogspud.com/wp-json/wp/v2/job").build()).execute().close()
        client.newCall(Request.Builder().url("https://evil-blogspud.com/wp-json/wp/v2/job").build()).execute().close()
        client.newCall(Request.Builder().url("https://example.com/image.png").build()).execute().close()

        assertNotNull(captured[0].header("Authorization"))
        assertNotNull(captured[1].header("Authorization"))
        assertNull(captured[2].header("Authorization"))
        assertNull(captured[3].header("Authorization"))
        assertNull(captured[4].header("Authorization"))
    }

    @Test
    fun authInterceptor_doesNotClearCredentialsOnThirdParty401() {
        val captured = mutableListOf<Request>()
        val interceptor = WordPressAuthInterceptor("user", "app-pass")
        val client = buildClientWithCapture(interceptor, responseCode = 401, captured = captured)

        client.newCall(Request.Builder().url("https://example.com/protected").build()).execute().close()

        assertTrue("Credentials must remain intact after 3rd-party 401", interceptor.hasCredentials())
        assertEquals(1, captured.size)
        assertNull(captured[0].header("Authorization"))
    }

    @Test
    fun mainActivity_routeAllowlistAcceptsKnownRoutesAndRejectsUntrusted() {
        assertTrue(MainActivity.isAllowedNavigationRoute("home_tab"))
        assertTrue(MainActivity.isAllowedNavigationRoute("notifications"))
        assertTrue(MainActivity.isAllowedNavigationRoute("job_detail/1234"))
        assertTrue(MainActivity.isAllowedNavigationRoute("apply_job/42"))
        assertTrue(MainActivity.isAllowedNavigationRoute("employer_detail/7"))
        assertTrue(MainActivity.isAllowedNavigationRoute("candidate_detail/99"))

        assertFalse(MainActivity.isAllowedNavigationRoute(null))
        assertFalse(MainActivity.isAllowedNavigationRoute(""))
        assertFalse(MainActivity.isAllowedNavigationRoute("unknown_route"))
        assertFalse(MainActivity.isAllowedNavigationRoute("job_detail/0"))
        assertFalse(MainActivity.isAllowedNavigationRoute("job_detail/-5"))
        assertFalse(MainActivity.isAllowedNavigationRoute("https://evil.example.com"))
    }

    @Test
    fun adMobConfig_respectsTestFlagOnlyInDebugAndDefaultsToProduction() {
        val original = AdMobConfig.useTestAds
        try {
            AdMobConfig.useTestAds = false
            assertFalse(AdMobConfig.shouldServeTestAds())
            assertEquals(AdMobConfig.BANNER_AD_UNIT_ID, AdMobConfig.bannerAdUnitId)
            assertEquals(AdMobConfig.INTERSTITIAL_AD_UNIT_ID, AdMobConfig.interstitialAdUnitId)
            assertEquals(AdMobConfig.REWARDED_AD_UNIT_ID, AdMobConfig.rewardedAdUnitId)
            assertEquals(AdMobConfig.NATIVE_FEED_AD_UNIT_ID, AdMobConfig.nativeFeedAdUnitId)
            assertEquals(AdMobConfig.NATIVE_LIST_DETAIL_AD_UNIT_ID, AdMobConfig.nativeListDetailAdUnitId)
            assertEquals(AdMobConfig.APP_OPEN_AD_UNIT_ID, AdMobConfig.appOpenAdUnitId)

            AdMobConfig.useTestAds = true
            assertEquals(BuildConfig.DEBUG, AdMobConfig.shouldServeTestAds())
            val expectedBanner = if (BuildConfig.DEBUG) AdMobConfig.TEST_BANNER_AD_UNIT_ID else AdMobConfig.BANNER_AD_UNIT_ID
            assertEquals(expectedBanner, AdMobConfig.bannerAdUnitId)
        } finally {
            AdMobConfig.useTestAds = original
        }
    }
}
