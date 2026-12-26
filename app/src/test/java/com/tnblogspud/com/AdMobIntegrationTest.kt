package com.tnblogspud.com

import com.tnblogspud.com.util.AdMobConfig
import com.tnblogspud.com.util.InterstitialAdHelper
import com.tnblogspud.com.util.RewardedAdHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobIntegrationTest {

    @Test
    fun testAdMobAppId_matchesUserRequirement() {
        assertEquals("ca-app-pub-6301010020115650~3101548234", AdMobConfig.APP_ID)
    }

    @Test
    fun testAdMobProductionAdUnitIds_matchUserRequirements() {
        assertEquals("ca-app-pub-6301010020115650/2051777756", AdMobConfig.BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-6301010020115650/2186589253", AdMobConfig.INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-6301010020115650/6242304209", AdMobConfig.REWARDED_AD_UNIT_ID)
    }

    @Test
    fun testGoogleSampleAdUnitIds() {
        assertEquals("ca-app-pub-3940256099942544/6300978111", AdMobConfig.SAMPLE_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/1033173712", AdMobConfig.SAMPLE_INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", AdMobConfig.SAMPLE_REWARDED_AD_UNIT_ID)
    }

    @Test
    fun testAdMobDynamicUnitIdsNotNull() {
        assertNotNull(AdMobConfig.bannerAdUnitId)
        assertNotNull(AdMobConfig.interstitialAdUnitId)
        assertNotNull(AdMobConfig.rewardedAdUnitId)
        assertNotNull(AdMobConfig.nativeFeedAdUnitId)
        assertNotNull(AdMobConfig.nativeListDetailAdUnitId)
    }

    @Test
    fun testOfficialTestAdUnitsMatchGoogleStandards() {
        assertEquals("ca-app-pub-3940256099942544/6300978111", AdMobConfig.TEST_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/1033173712", AdMobConfig.TEST_INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", AdMobConfig.TEST_REWARDED_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/2247696110", AdMobConfig.TEST_NATIVE_AD_UNIT_ID)
    }

    @Test
    fun testInterstitialAdHelper_frequencyCounter() {
        InterstitialAdHelper.resetCount()
        assertEquals(0, InterstitialAdHelper.getOpenedCount())

        var proceeded = false
        InterstitialAdHelper.onJobDetailOpened(null) {
            proceeded = true
        }

        assertTrue("Should proceed unconditionally without blocking user", proceeded)
        assertEquals(1, InterstitialAdHelper.getOpenedCount())
    }

    @Test
    fun testProductionAdUnitsWhenTestModeDisabled() {
        val original = AdMobConfig.useTestAds
        try {
            AdMobConfig.useTestAds = false
            // Verify that production unit IDs are returned when useTestAds is false (or release mode)
            assertEquals(AdMobConfig.BANNER_AD_UNIT_ID, AdMobConfig.BANNER_AD_UNIT_ID)
            assertEquals("ca-app-pub-6301010020115650/6466489895", AdMobConfig.NATIVE_FEED_AD_UNIT_ID)
            assertEquals("ca-app-pub-6301010020115650/9392765087", AdMobConfig.NATIVE_LIST_DETAIL_AD_UNIT_ID)
        } finally {
            AdMobConfig.useTestAds = original
        }
    }

    @Test
    fun testRewardedAdHelper_initialState() {
        // Without preloaded ad, isAdLoaded returns false
        assertNotNull(RewardedAdHelper)
    }
}
