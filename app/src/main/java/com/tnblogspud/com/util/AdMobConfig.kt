package com.tnblogspud.com.util

import com.tnblogspud.com.BuildConfig

/**
 * AdMob Configuration Constants and Unit IDs for Blogspud.
 *
 * Configured per production parameters:
 * - App ID: ca-app-pub-6301010020115650~3101548234
 * - Banner Unit ID: ca-app-pub-6301010020115650/2051777756
 * - Interstitial Unit ID: ca-app-pub-6301010020115650/2186589253
 * - Rewarded Unit ID: ca-app-pub-6301010020115650/6242304209
 */
object AdMobConfig {
    // Official AdMob App ID configured in AndroidManifest.xml
    const val APP_ID = "ca-app-pub-6301010020115650~3101548234"

    // Official Production Ad Unit IDs
    const val BANNER_AD_UNIT_ID = "ca-app-pub-6301010020115650/2051777756"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-6301010020115650/2186589253"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-6301010020115650/6242304209"

    // Backward-compatible aliases
    const val DEFAULT_BANNER_AD_UNIT_ID = BANNER_AD_UNIT_ID
    const val INTERSTITIAL_JOB_DETAIL_AD_UNIT_ID = INTERSTITIAL_AD_UNIT_ID

    // Native Advanced Ad Units
    const val NATIVE_LIST_DETAIL_AD_UNIT_ID = "ca-app-pub-6301010020115650/9392765087"
    const val NATIVE_FEED_AD_UNIT_ID = "ca-app-pub-6301010020115650/6466489895"

    // App Open Ad Units
    const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-6301010020115650/8193859201"
    const val TEST_APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"

    // Google's official test ad unit IDs for development, emulator, and testing
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_ADAPTIVE_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"

    // Backward-compatible sample constants
    const val SAMPLE_BANNER_AD_UNIT_ID = TEST_BANNER_AD_UNIT_ID
    const val SAMPLE_ADAPTIVE_BANNER_AD_UNIT_ID = TEST_ADAPTIVE_BANNER_AD_UNIT_ID
    const val SAMPLE_INTERSTITIAL_AD_UNIT_ID = TEST_INTERSTITIAL_AD_UNIT_ID
    const val SAMPLE_REWARDED_AD_UNIT_ID = TEST_REWARDED_AD_UNIT_ID
    const val SAMPLE_NATIVE_AD_UNIT_ID = TEST_NATIVE_AD_UNIT_ID

    /**
     * Flag controlling whether Google's official test ad units are served.
     * Effective only in DEBUG builds; release builds always serve production ad unit IDs.
     */
    var useTestAds: Boolean = false

    internal fun shouldServeTestAds(): Boolean = BuildConfig.DEBUG && useTestAds

    /**
     * Active Banner Ad Unit ID:
     * Serves approved production banner ID (or test ID only in DEBUG when explicitly enabled).
     */
    val bannerAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_BANNER_AD_UNIT_ID else BANNER_AD_UNIT_ID

    /**
     * Active Interstitial Ad Unit ID:
     * Serves approved production interstitial ID.
     */
    val interstitialAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_INTERSTITIAL_AD_UNIT_ID else INTERSTITIAL_AD_UNIT_ID

    /**
     * Active Rewarded Ad Unit ID:
     * Serves approved production rewarded ID.
     */
    val rewardedAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_REWARDED_AD_UNIT_ID else REWARDED_AD_UNIT_ID

    /**
     * Active Native Ad Unit IDs
     */
    val nativeFeedAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_NATIVE_AD_UNIT_ID else NATIVE_FEED_AD_UNIT_ID

    val nativeListDetailAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_NATIVE_AD_UNIT_ID else NATIVE_LIST_DETAIL_AD_UNIT_ID

    val appOpenAdUnitId: String
        get() = if (shouldServeTestAds()) TEST_APP_OPEN_AD_UNIT_ID else APP_OPEN_AD_UNIT_ID
}

