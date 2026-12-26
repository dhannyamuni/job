package com.tnblogspud.com.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages Google AdMob Rewarded Video Advertisements for Blogspud.
 *
 * Requirements:
 * - Enabled only when the application provides a genuine, clearly explained in-app reward
 *   (e.g., Unlocking VIP Fast-Track HR Priority Application status on job listings).
 * - User always chooses whether to watch.
 * - Grants reward strictly when SDK confirms that the reward has been earned (onUserEarnedReward).
 * - Prevents duplicate rewards and handles skipped ads, failures, and cancellations.
 * - Ad unit: ca-app-pub-6301010020115650/6242304209
 */
object RewardedAdHelper {
    private const val TAG = "RewardedAdHelper"

    private var rewardedAd: RewardedAd? = null
    private val isLoading = AtomicBoolean(false)

    /**
     * Preloads a Rewarded Ad in the background.
     */
    fun preload(context: Context) {
        if (rewardedAd != null || isLoading.get()) return

        isLoading.set(true)
        val adUnitId = AdMobConfig.rewardedAdUnitId
        val adRequest = AdRequest.Builder().build()

        try {
            RewardedAd.load(
                context.applicationContext,
                adUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoading.set(false)
                        Log.d(TAG, "Rewarded ad loaded successfully.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        isLoading.set(false)
                        Log.d(TAG, "Rewarded ad failed to load: ${error.message} (code ${error.code})")
                    }
                }
            )
        } catch (e: Throwable) {
            isLoading.set(false)
            Log.e(TAG, "Error initiating rewarded ad load", e)
        }
    }

    /**
     * Checks if a rewarded ad is currently ready to be displayed.
     */
    fun isAdLoaded(): Boolean = rewardedAd != null

    /**
     * Shows the preloaded rewarded ad if available.
     *
     * @param activity Hosting Activity to render the full-screen rewarded video.
     * @param onRewardEarned Callback invoked only when the SDK verifies that the user watched the required ad duration.
     * @param onAdDismissed Callback invoked when the ad is closed (whether rewarded or not).
     * @param onAdFailed Callback invoked if the ad failed to show or was not loaded.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: (RewardItem) -> Unit,
        onAdDismissed: () -> Unit = {},
        onAdFailed: (String) -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onAdFailed("Activity is invalid or finishing")
            return
        }

        val appContext = activity.applicationContext
        val currentAd = rewardedAd
        if (currentAd == null) {
            preload(appContext)
            onAdFailed("Video sponsor is currently buffering. Please try again in a moment.")
            return
        }

        var rewardGranted = false

        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preload(appContext)
                onAdDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                preload(appContext)
                onAdFailed(adError.message)
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded ad displayed to user.")
            }
        }

        try {
            currentAd.show(activity) { rewardItem ->
                if (!rewardGranted) {
                    rewardGranted = true
                    Log.d(TAG, "User legitimately earned reward: ${rewardItem.amount} ${rewardItem.type}")
                    onRewardEarned(rewardItem)
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Exception showing rewarded ad", e)
            rewardedAd = null
            preload(appContext)
            onAdFailed(e.message ?: "Failed to display rewarded ad")
        }
    }
}
