package com.tnblogspud.com.ui.components

import android.os.Build
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.tnblogspud.com.util.AdMobConfig

/**
 * Reusable Google AdMob Banner view for Jetpack Compose.
 *
 * Requirements:
 * - Loads official Google AdMob anchored adaptive banner ads responsive to screen width.
 * - Only displays when AdMob returns a genuine, valid ad.
 * - When no ad is available or loading fails, completely collapses container and hides unused space.
 * - Free of unwanted black border strokes or harsh containers.
 * - Designed to sit cleanly above bottom navigation without obscuring job content or buttons.
 */
@Composable
fun AdMobBannerView(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobConfig.bannerAdUnitId,
    adSize: AdSize = AdSize.BANNER,
    isDockedMenuBar: Boolean = false
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val responsiveAdSize = remember(screenWidthDp) {
        try {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, screenWidthDp)
        } catch (_: Throwable) {
            adSize
        }
    }

    var isAdLoaded by remember { mutableStateOf(false) }

    Box(
        modifier = if (isAdLoaded) {
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .testTag("admob_banner_card")
        } else {
            Modifier
                .fillMaxWidth()
                .height(0.dp)
        },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isAdLoaded) Modifier.padding(vertical = 4.dp) else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AndroidView(
                modifier = if (isAdLoaded) {
                    Modifier
                        .fillMaxWidth()
                        .testTag("admob_banner_view")
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(0.dp)
                },
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(responsiveAdSize)
                        this.adUnitId = adUnitId
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                super.onAdLoaded()
                                isAdLoaded = true
                                visibility = View.VISIBLE
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                super.onAdFailedToLoad(error)
                                isAdLoaded = false
                                visibility = View.GONE
                            }
                        }
                        try {
                            loadAd(AdRequest.Builder().build())
                        } catch (_: Throwable) {
                            isAdLoaded = false
                        }
                    }
                },
                update = { adView ->
                    adView.visibility = if (isAdLoaded) View.VISIBLE else View.GONE
                },
                onRelease = { adView ->
                    try {
                        adView.destroy()
                    } catch (_: Throwable) {}
                }
            )
        }
    }
}
