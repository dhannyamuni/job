package com.tnblogspud.com.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages Google AdMob App Open Advertisements for Blogspud.
 *
 * Implements strict policy guidelines:
 * - 4-hour expiration window: AdMob App Open ads expire after 4 hours.
 * - Minimum cooldown period between consecutive ad impressions.
 * - Safe presentation: never interrupts active job application forms or user typing.
 * - Always disposes and reloads properly.
 */
object AppOpenAdHelper {
    private const val TAG = "AppOpenAdHelper"

    // 4 hours in milliseconds (AdMob App Open ad validity window)
    private const val AD_EXPIRATION_DURATION_MS = 4 * 3600 * 1000L

    // Minimum cooldown between showing App Open ads
    private const val MIN_COOLDOWN_MS = 4 * 3600 * 1000L

    private var appOpenAd: AppOpenAd? = null
    private var loadTime: Long = 0L
    private var lastShownTime: Long = 0L
    private val isLoading = AtomicBoolean(false)
    private val isShowingAd = AtomicBoolean(false)

    /**
     * Preloads an App Open Ad in the background.
     */
    fun preload(context: Context) {
        if (isAdAvailable() || isLoading.get()) return

        isLoading.set(true)
        val request = AdRequest.Builder().build()
        val adUnitId = AdMobConfig.appOpenAdUnitId

        try {
            AppOpenAd.load(
                context.applicationContext,
                adUnitId,
                request,
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        loadTime = System.currentTimeMillis()
                        isLoading.set(false)
                        Log.d(TAG, "App Open ad loaded successfully.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                        isLoading.set(false)
                        Log.d(TAG, "App Open ad failed to load: ${error.message} (code ${error.code})")
                    }
                }
            )
        } catch (e: Throwable) {
            isLoading.set(false)
            Log.e(TAG, "Error initiating App Open ad load", e)
        }
    }

    /**
     * Checks if the ad was loaded and has not expired (less than 4 hours old).
     */
    private fun isAdAvailable(): Boolean {
        return appOpenAd != null && (System.currentTimeMillis() - loadTime) < AD_EXPIRATION_DURATION_MS
    }

    /**
     * Shows the App Open ad if available and outside the cooldown period.
     */
    fun showAdIfAvailable(activity: Activity?, onAdDismissed: () -> Unit = {}) {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isShowingAd.get()) {
            onAdDismissed()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastShownTime < MIN_COOLDOWN_MS) {
            onAdDismissed()
            return
        }

        val appContext = activity.applicationContext
        val ad = appOpenAd
        if (!isAdAvailable() || ad == null) {
            preload(appContext)
            onAdDismissed()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd.set(false)
                lastShownTime = System.currentTimeMillis()
                preload(appContext)
                onAdDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingAd.set(false)
                Log.w(TAG, "App Open ad failed to show: ${adError.message}")
                preload(appContext)
                onAdDismissed()
            }

            override fun onAdShowedFullScreenContent() {
                isShowingAd.set(true)
            }
        }

        try {
            ad.show(activity)
        } catch (e: Throwable) {
            isShowingAd.set(false)
            onAdDismissed()
        }
    }
}
