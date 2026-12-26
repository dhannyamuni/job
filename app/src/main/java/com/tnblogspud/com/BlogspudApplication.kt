package com.tnblogspud.com

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.tnblogspud.com.data.api.RetrofitClient
import com.tnblogspud.com.service.BlogspudFirebaseMessagingService
import com.tnblogspud.com.util.InterstitialAdHelper
import com.tnblogspud.com.util.NotificationHelper

class BlogspudApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        // Ensure no corrupt nested Code Cache directory exists inside Chromium's HTTP Cache
        try {
            val invalidNestedDir = java.io.File(cacheDir, "WebView/Default/HTTP Cache/Code Cache")
            if (invalidNestedDir.exists()) {
                invalidNestedDir.deleteRecursively()
            }
        } catch (_: Throwable) {}

        // Initialize Android Notification Channels (API 26+)
        NotificationHelper.createNotificationChannels(this)

        // Initialize Firebase & FCM Token Management
        initializeFirebaseCloudMessaging()

        // Initialize Retrofit Client with cache
        RetrofitClient.init(this)

        // Initialize Google Mobile Ads SDK with test devices and test ad configuration
        initializeGoogleMobileAds()
    }

    /**
     * Initializes Firebase Cloud Messaging safely. Auto-init is disabled
     * to avoid registration hard failures in environments without active FCM (such as emulators).
     * If a valid token exists, topic subscriptions are kept in sync.
     */
    fun initializeFirebaseCloudMessaging() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            // Explicitly disable auto-init to prevent background topic sync hard failure exceptions
            FirebaseMessaging.getInstance().isAutoInitEnabled = false

            val prefs = getSharedPreferences("blogspud_prefs", MODE_PRIVATE)
            val existingToken = prefs.getString(BlogspudFirebaseMessagingService.PREF_FCM_TOKEN, null)
            if (!existingToken.isNullOrBlank()) {
                BlogspudFirebaseMessagingService.subscribeToTopics(this)
            } else if (BuildConfig.DEBUG) {
                android.util.Log.d("BlogspudApplication", "FCM token not yet assigned; deferring registration until available.")
            }
        } catch (e: Throwable) {
            android.util.Log.e("BlogspudApplication", "Error during Firebase Cloud Messaging initialization", e)
        }
    }

    /**
     * Initializes the Google Mobile Ads SDK on a background thread as recommended,
     * configures test device IDs only in debug builds, and preloads initial ads.
     */
    fun initializeGoogleMobileAds() {
        val executor = java.util.concurrent.Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                // Only register emulator test device ID in debug builds
                val requestConfigBuilder = com.google.android.gms.ads.RequestConfiguration.Builder()
                    .setPublisherPrivacyPersonalizationState(
                        com.google.android.gms.ads.RequestConfiguration.PublisherPrivacyPersonalizationState.DISABLED
                    )
                if (BuildConfig.DEBUG) {
                    requestConfigBuilder.setTestDeviceIds(
                        listOf(com.google.android.gms.ads.AdRequest.DEVICE_ID_EMULATOR)
                    )
                }
                com.google.android.gms.ads.MobileAds.setRequestConfiguration(requestConfigBuilder.build())

                // Disable mediation adapters since BlogSpud uses direct AdMob ad units exclusively;
                // this prevents mediation adapters from attempting to bind unavailable measurement services on emulators
                com.google.android.gms.ads.MobileAds.disableMediationAdapterInitialization(this)

                // Initialize Google Mobile Ads SDK
                com.google.android.gms.ads.MobileAds.initialize(this) { status ->
                    if (BuildConfig.DEBUG) {
                        android.util.Log.d(
                            "BlogspudApplication",
                            "Google Mobile Ads SDK initialized successfully. Adapters: ${status.adapterStatusMap.keys}"
                        )
                    }
                    // Preload interstitial ad
                    InterstitialAdHelper.preload(this)
                }
            } catch (e: Throwable) {
                android.util.Log.e("BlogspudApplication", "Error initializing Google Mobile Ads SDK", e)
            } finally {
                executor.shutdown()
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { RetrofitClient.imageOkHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(60L * 1024 * 1024) // 60MB disk cache for fast offline / repeated viewing
                    .build()
            }
            .crossfade(150)
            .allowHardware(false) // Disable hardware bitmaps to prevent Mesa rendernode errors in emulator/software rendering environments
            .allowRgb565(true)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .build()
    }
}
