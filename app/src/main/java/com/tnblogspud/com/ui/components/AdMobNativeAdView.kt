package com.tnblogspud.com.ui.components

import android.content.Context
import android.os.Build
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.tnblogspud.com.util.AdMobConfig

/**
 * Reusable Google AdMob Native Advanced AdView for Jetpack Compose.
 *
 * Implements:
 * - Proper NativeAdView container layout with all required registered assets (headline, body,
 *   advertiser, icon, mediaView, and callToActionView).
 * - Clear "Ad" / "Sponsored" attribution badge and dedicated top-right slot for AdChoices overlay.
 * - Official MediaView integration preventing clipped images and aspect ratio distortions.
 * - Soft modern Material 3 styling without harsh black borders or layout overlaps.
 * - Prevents duplicate ad requests and duplicate impression bindings on recomposition.
 * - Collapses completely if no ad is available or request fails.
 */
@Composable
fun AdMobNativeAdView(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobConfig.nativeFeedAdUnitId
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    var loadedNativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var adFailed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            loadedNativeAd?.destroy()
        }
    }

    LaunchedEffect(adUnitId) {
        loadNativeAd(
            context = context,
            adUnitId = adUnitId,
            onAdLoaded = { ad ->
                loadedNativeAd?.destroy()
                loadedNativeAd = ad
                adFailed = false
            },
            onAdFailed = {
                adFailed = true
            }
        )
    }

    val ad = loadedNativeAd
    if (ad != null && !adFailed) {
        var lastBoundAd by remember { mutableStateOf<NativeAd?>(null) }

        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("admob_native_ad_card"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                factory = { ctx ->
                    createNativeAdViewGroup(ctx, isDark).apply {
                        populateNativeAdView(this, ad, isDark)
                        lastBoundAd = ad
                    }
                },
                update = { nativeAdView ->
                    if (lastBoundAd !== ad) {
                        populateNativeAdView(nativeAdView, ad, isDark)
                        lastBoundAd = ad
                    }
                }
            )
        }
    }
}

private fun loadNativeAd(
    context: Context,
    adUnitId: String,
    onAdLoaded: (NativeAd) -> Unit,
    onAdFailed: () -> Unit
) {
    try {
        val adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { nativeAd ->
                onAdLoaded(nativeAd)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    super.onAdFailedToLoad(error)
                    onAdFailed()
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .setReturnUrlsForImageAssets(false)
                    .setRequestMultipleImages(false)
                    .setVideoOptions(
                        VideoOptions.Builder()
                            .setStartMuted(true)
                            .build()
                    )
                    .build()
            )
            .build()

        adLoader.loadAd(AdRequest.Builder().build())
    } catch (_: Throwable) {
        onAdFailed()
    }
}

private fun createNativeAdViewGroup(context: Context, isDark: Boolean): NativeAdView {
    val nativeAdView = NativeAdView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val rootLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // Top Header: "Ad" policy badge + top-right clearance for AdChoices icon
    val topHeader = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 8
        }
    }

    val badgeTextView = TextView(context).apply {
        text = context.getString(com.tnblogspud.com.R.string.ad_badge_label)
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (isDark) AndroidColor.parseColor("#38BDF8") else AndroidColor.parseColor("#0284C7"))
        val bg = GradientDrawable().apply {
            cornerRadius = 6f
            setColor(if (isDark) AndroidColor.parseColor("#1E293B") else AndroidColor.parseColor("#E0F2FE"))
        }
        background = bg
        setPadding(12, 4, 12, 4)
    }
    topHeader.addView(badgeTextView)

    // Flexible space so ADCHOICES_TOP_RIGHT has unobstructed corner space
    val spacer = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
    }
    topHeader.addView(spacer)
    rootLayout.addView(topHeader)

    // Row: Icon + Headline + Advertiser/Store
    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // App/Advertiser Icon
    val iconView = ImageView(context).apply {
        id = View.generateViewId()
        val sizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            40f,
            context.resources.displayMetrics
        ).toInt()
        layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
            rightMargin = 12
        }
        scaleType = ImageView.ScaleType.FIT_CENTER
    }
    headerRow.addView(iconView)
    nativeAdView.iconView = iconView

    // Headline & Advertiser column
    val titleCol = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    val headlineView = TextView(context).apply {
        id = View.generateViewId()
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (isDark) AndroidColor.parseColor("#F1F5F9") else AndroidColor.parseColor("#0F172A"))
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    titleCol.addView(headlineView)
    nativeAdView.headlineView = headlineView

    val advertiserView = TextView(context).apply {
        id = View.generateViewId()
        textSize = 12f
        setTextColor(if (isDark) AndroidColor.parseColor("#94A3B8") else AndroidColor.parseColor("#64748B"))
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    titleCol.addView(advertiserView)
    nativeAdView.advertiserView = advertiserView

    headerRow.addView(titleCol)
    rootLayout.addView(headerRow)

    // Body Text
    val bodyView = TextView(context).apply {
        id = View.generateViewId()
        textSize = 12.5f
        setTextColor(if (isDark) AndroidColor.parseColor("#CBD5E1") else AndroidColor.parseColor("#334155"))
        maxLines = 3
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 6
            bottomMargin = 6
        }
    }
    rootLayout.addView(bodyView)
    nativeAdView.bodyView = bodyView

    // MediaView for visual images/video (official AdMob component, avoids distortion & clipping)
    val mediaView = MediaView(context).apply {
        id = View.generateViewId()
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 160f, context.resources.displayMetrics).toInt()
        ).apply {
            topMargin = 4
            bottomMargin = 8
        }
        visibility = View.GONE
    }
    rootLayout.addView(mediaView)
    nativeAdView.mediaView = mediaView

    // Call To Action Button
    val ctaButton = Button(context).apply {
        id = View.generateViewId()
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(AndroidColor.WHITE)
        val buttonBg = GradientDrawable().apply {
            cornerRadius = 16f
            setColor(if (isDark) AndroidColor.parseColor("#0284C7") else AndroidColor.parseColor("#0A2540"))
        }
        background = buttonBg
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 40f, context.resources.displayMetrics).toInt()
        ).apply {
            topMargin = 4
        }
    }
    rootLayout.addView(ctaButton)
    nativeAdView.callToActionView = ctaButton

    nativeAdView.addView(rootLayout)
    return nativeAdView
}

private fun populateNativeAdView(nativeAdView: NativeAdView, nativeAd: NativeAd, isDark: Boolean) {
    // Headline (Required)
    (nativeAdView.headlineView as? TextView)?.apply {
        text = nativeAd.headline ?: "Sponsored"
        visibility = View.VISIBLE
    }

    // Body (Optional)
    (nativeAdView.bodyView as? TextView)?.apply {
        val body = nativeAd.body
        if (!body.isNullOrBlank()) {
            text = body
            visibility = View.VISIBLE
        } else {
            visibility = View.GONE
        }
    }

    // Advertiser or Store (Optional)
    (nativeAdView.advertiserView as? TextView)?.apply {
        val adv = nativeAd.advertiser ?: nativeAd.store
        if (!adv.isNullOrBlank()) {
            text = adv
            visibility = View.VISIBLE
        } else {
            visibility = View.GONE
        }
    }

    // Icon (Optional)
    (nativeAdView.iconView as? ImageView)?.apply {
        val iconDrawable = nativeAd.icon?.drawable
        if (iconDrawable != null) {
            setImageDrawable(iconDrawable)
            visibility = View.VISIBLE
        } else {
            visibility = View.GONE
        }
    }

    // MediaView (Images and/or Video)
    (nativeAdView.mediaView as? MediaView)?.apply {
        val mediaContent = nativeAd.mediaContent
        if (mediaContent != null && (mediaContent.hasVideoContent() || nativeAd.images.isNotEmpty())) {
            setMediaContent(mediaContent)
            visibility = View.VISIBLE
        } else {
            visibility = View.GONE
        }
    }

    // Call To Action (Optional)
    (nativeAdView.callToActionView as? Button)?.apply {
        val cta = nativeAd.callToAction
        text = if (!cta.isNullOrBlank()) cta else "Learn More"
        visibility = View.VISIBLE
    }

    // Register native ad with NativeAdView for proper click attribution and impression logging
    nativeAdView.setNativeAd(nativeAd)
}


