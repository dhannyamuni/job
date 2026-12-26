package com.tnblogspud.com.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Manages Full-Page Interstitial Ads for Blogspud.
 *
 * Requirements:
 * - Preload interstitial ads in the background.
 * - Display only at natural breaks in navigation or after completed user actions.
 * - Do not interrupt job searches, reading, applications, or phone calls.
 * - Apply sensible frequency limits (interval-based cooldown + action count).
 * - Never display an ad before it has successfully loaded.
 * - Reload the ad after dismissal.
 * - Uses Ad Unit ID: ca-app-pub-6301010020115650/2186589253
 */
object InterstitialAdHelper {
    private const val TAG = "InterstitialAdHelper"

    // Sensible frequency limits:
    // Minimum 45 seconds cooldown between interstitials
    private const val MIN_INTERVAL_BETWEEN_ADS_MS = 45_000L

    // Counter of job details opened
    private val jobDetailsOpenedCount = AtomicInteger(0)

    // Timestamp when the last interstitial was successfully shown
    private var lastAdShownTimestamp: Long = 0L

    private var interstitialAd: InterstitialAd? = null
    private val isLoading = AtomicBoolean(false)

    /**
     * Preloads an Interstitial Ad in the background so it is instantly ready.
     */
    fun preload(context: Context) {
        if (interstitialAd != null || isLoading.get()) return

        isLoading.set(true)
        val adRequest = AdRequest.Builder().build()
        val adUnitId = AdMobConfig.interstitialAdUnitId

        try {
            InterstitialAd.load(
                context.applicationContext,
                adUnitId,
                adRequest,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoading.set(false)
                        Log.d(TAG, "Interstitial ad loaded successfully.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoading.set(false)
                        Log.d(TAG, "Interstitial ad failed to load: ${error.message} (code: ${error.code})")
                    }
                }
            )
        } catch (e: Throwable) {
            isLoading.set(false)
            Log.e(TAG, "Error initiating interstitial load", e)
        }
    }

    /**
     * Checks if an interstitial is loaded and the frequency cooldown has passed.
     */
    fun isReady(): Boolean {
        val now = System.currentTimeMillis()
        val timeSinceLast = now - lastAdShownTimestamp
        return interstitialAd != null && timeSinceLast >= MIN_INTERVAL_BETWEEN_ADS_MS
    }

    /**
     * Called at natural navigation breaks (e.g., when a user taps to open a job detail).
     *
     * Adheres to:
     * - Every 3rd job detail opened.
     * - Frequency limit (at least 45 seconds since last shown ad).
     * - Never blocks navigation: always calls [onProceed].
     */
    fun onJobDetailOpened(activity: Activity?, onProceed: () -> Unit) {
        val count = jobDetailsOpenedCount.incrementAndGet()
        val now = System.currentTimeMillis()
        val timeSinceLast = now - lastAdShownTimestamp

        val currentAd = interstitialAd
        val isFrequencyAllowed = timeSinceLast >= MIN_INTERVAL_BETWEEN_ADS_MS
        val isNaturalBreak = (count % 3 == 0)

        val canShow = isNaturalBreak && isFrequencyAllowed && currentAd != null &&
            activity != null && !activity.isFinishing && !activity.isDestroyed
        if (canShow) {
            val appContext = activity.applicationContext
            currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    lastAdShownTimestamp = System.currentTimeMillis()
                    preload(appContext)
                    onProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Failed to show interstitial: ${adError.message}")
                    interstitialAd = null
                    preload(appContext)
                    onProceed()
                }

                override fun onAdShowedFullScreenContent() {
                    lastAdShownTimestamp = System.currentTimeMillis()
                }
            }

            try {
                currentAd.show(activity)
            } catch (e: Throwable) {
                Log.e(TAG, "Error displaying interstitial ad", e)
                interstitialAd = null
                preload(appContext)
                onProceed()
            }
        } else {
            // Ad not ready or frequency cooldown active: proceed without blocking user
            activity?.applicationContext?.let { preload(it) }
            onProceed()
        }
    }

    /**
     * Called after a completed user action (e.g. after job application has been successfully submitted).
     */
    fun onActionCompleted(activity: Activity?, onProceed: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        val timeSinceLast = now - lastAdShownTimestamp

        val currentAd = interstitialAd
        val canShow = timeSinceLast >= MIN_INTERVAL_BETWEEN_ADS_MS && currentAd != null &&
            activity != null && !activity.isFinishing && !activity.isDestroyed
        if (canShow) {
            val appContext = activity.applicationContext
            currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    lastAdShownTimestamp = System.currentTimeMillis()
                    preload(appContext)
                    onProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    interstitialAd = null
                    preload(appContext)
                    onProceed()
                }

                override fun onAdShowedFullScreenContent() {
                    lastAdShownTimestamp = System.currentTimeMillis()
                }
            }

            try {
                currentAd.show(activity)
            } catch (e: Throwable) {
                interstitialAd = null
                preload(appContext)
                onProceed()
            }
        } else {
            activity?.applicationContext?.let { preload(it) }
            onProceed()
        }
    }

    /**
     * For inspection/testing.
     */
    fun getOpenedCount(): Int = jobDetailsOpenedCount.get()

    fun resetCount() {
        jobDetailsOpenedCount.set(0)
        lastAdShownTimestamp = 0L
    }
}
