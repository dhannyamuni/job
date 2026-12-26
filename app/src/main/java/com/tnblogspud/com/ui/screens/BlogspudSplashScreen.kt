package com.tnblogspud.com.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Professional Blogspud Jobs Welcome / Startup Screen.
 *
 * App Launch Flow:
 * App Launch
 *    ↓
 * Blogspud Jobs Welcome Screen (~2.0s timing with background data preloading)
 *    ↓
 * Logo + BLOGSPUD JOBS
 *    ↓
 * “Find Your Dream Job”
 *    ↓
 * “Find Jobs. Hire Talent. Grow Together.”
 *    ↓
 * blogspud.com
 *    ↓
 * Open the Jobs screen
 */
@Composable
fun BlogspudSplashScreen(
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier,
    logoUrl: String = "https://blogspud.com/wp-content/uploads/2026/08/Tirupur-Jobs-Garments-.png"
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }

    // Coordinated Animation Controllers for smooth ~2-second startup timeline
    val ambientGlowAlpha = remember { Animatable(0f) }
    val emblemAlpha = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.86f) }
    val sweepRotation = remember { Animatable(0f) }
    val sweepAlpha = remember { Animatable(0f) }
    val shineProgress = remember { Animatable(-0.5f) }

    val brandNameAlpha = remember { Animatable(0f) }
    val brandNameSlide = remember { Animatable(14f) }
    val headlineAlpha = remember { Animatable(0f) }
    val supportingAlpha = remember { Animatable(0f) }
    val domainAlpha = remember { Animatable(0f) }

    val easeSmoothOut = remember { CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            // [0.0 - 0.25s] Ambient glow + B emblem emerges
            launch {
                ambientGlowAlpha.animateTo(
                    targetValue = 0.95f,
                    animationSpec = tween(durationMillis = 250, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                emblemAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                emblemScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 300, easing = easeSmoothOut)
                )
            }

            // [0.15 - 0.55s] Circular light sweep accent around B emblem
            launch {
                delay(150)
                launch {
                    sweepAlpha.animateTo(
                        targetValue = 0.85f,
                        animationSpec = tween(durationMillis = 150)
                    )
                    delay(150)
                    sweepAlpha.animateTo(
                        targetValue = 0.25f,
                        animationSpec = tween(durationMillis = 150)
                    )
                }
                sweepRotation.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }

            // [0.25 - 0.6s] Subtle shine passes across B emblem
            launch {
                delay(250)
                shineProgress.animateTo(
                    targetValue = 1.5f,
                    animationSpec = tween(durationMillis = 350, easing = LinearEasing)
                )
            }

            // [0.2 - 0.5s] Brand Name: BLOGSPUD JOBS emerges
            launch {
                delay(200)
                launch {
                    brandNameAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                }
                launch {
                    brandNameSlide.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = easeSmoothOut)
                    )
                }
            }

            // [0.35 - 0.65s] “Find Your Dream Job” headline appears
            launch {
                delay(350)
                headlineAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            }

            // [0.5 - 0.8s] “Find Jobs. Hire Talent. Grow Together.” supporting message
            launch {
                delay(500)
                supportingAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            }

            // [0.65 - 0.95s] Clean domain: blogspud.com
            launch {
                delay(650)
                domainAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                )
            }

            // Exactly ~1.1 seconds total display before smoothly advancing to the Jobs screen
            delay(1100)
            onAnimationFinished()
        }
    }

    // Clean, premium dark canvas
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060D19))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onAnimationFinished // Allow user to tap and enter immediately if desired
            )
            .testTag("blogspud_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Soft Ambient Depth Glow behind the center composition
        Canvas(
            modifier = Modifier
                .size(360.dp)
                .alpha(ambientGlowAlpha.value)
        ) {
            val centerOffset = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F3863).copy(alpha = 0.65f),
                        Color(0xFF007A78).copy(alpha = 0.35f),
                        Color(0xFF0284C7).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = centerOffset,
                    radius = size.width / 2f
                ),
                radius = size.width / 2f,
                center = centerOffset
            )
        }

        // Primary Center Composition
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // 1. Prominent Blogspud B Logo with sweep and shine
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .scale(emblemScale.value)
                    .alpha(emblemAlpha.value)
                    .testTag("splash_blogspud_logo")
            ) {
                // Circular Light Sweep Ring around B emblem
                Canvas(
                    modifier = Modifier
                        .size(114.dp)
                        .alpha(sweepAlpha.value)
                ) {
                    val strokeWidth = 2.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    rotate(degrees = sweepRotation.value, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF00E5FF).copy(alpha = 0.15f),
                                    Color(0xFF00E5FF).copy(alpha = 0.95f),
                                    Color(0xFFFFB300).copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // Inner B Emblem Container
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(94.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0F2644),
                                    Color(0xFF08162A)
                                )
                            )
                        )
                ) {
                    // Crisp Vector Emblem for instantaneous, flawless local rendering without GPU rendernode or network dependencies
                    BlogspudEmblemVector(
                        modifier = Modifier.size(68.dp)
                    )

                    // Specular Shine Sweep across the B emblem
                    if (shineProgress.value > -0.4f && shineProgress.value < 1.4f) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(26.dp))
                        ) {
                            val w = size.width
                            val h = size.height
                            val progress = shineProgress.value
                            val startX = (progress * (w + h)) - h
                            val startY = 0f
                            val endX = startX + 40.dp.toPx()
                            val endY = h

                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.2f),
                                        Color(0xFF00E5FF).copy(alpha = 0.45f),
                                        Color.White.copy(alpha = 0.2f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY)
                                ),
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = 32.dp.toPx()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Brand Name: BLOGSPUD JOBS
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(0, brandNameSlide.value.dp.roundToPx()) }
                    .alpha(brandNameAlpha.value)
                    .testTag("splash_brand_title")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BLOGSPUD",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp,
                            fontFamily = FontFamily.SansSerif
                        ),
                        color = Color(0xFFF8FAFC)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "JOBS",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp
                            ),
                            color = Color(0xFF00E5FF),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Welcome Headline: “Find Your Dream Job”
            Text(
                text = "Find Your Dream Job",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    fontFamily = FontFamily.SansSerif
                ),
                color = Color(0xFF38BDF8),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(headlineAlpha.value)
                    .testTag("splash_dream_job_text")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Supporting Message: “Find Jobs. Hire Talent. Grow Together.”
            Text(
                text = "Find Jobs. Hire Talent. Grow Together.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.3.sp,
                    fontFamily = FontFamily.SansSerif
                ),
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(supportingAlpha.value)
                    .testTag("splash_supporting_text")
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Clean public domain: blogspud.com (Never showing any internal WordPress API path)
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = Color(0xFF101E33).copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E3557)),
                modifier = Modifier
                    .alpha(domainAlpha.value)
                    .testTag("splash_domain_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00E5FF))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "blogspud.com",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }
    }
}

/**
 * Clean Vector Representation of the stylized B Briefcase emblem.
 */
@Composable
private fun BlogspudEmblemVector(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val primaryBlue = Color(0xFF38BDF8)
        val deepNavy = Color(0xFF0284C7)
        val goldAccent = Color(0xFFFFB300)
        val cyanSparkle = Color(0xFF00E5FF)

        // Handle
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.32f, h * 0.16f),
            size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            style = Stroke(width = 2.2.dp.toPx())
        )

        // Left vertical column
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(primaryBlue, deepNavy)),
            topLeft = Offset(w * 0.20f, h * 0.28f),
            size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.54f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Top Loop of B
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(primaryBlue, cyanSparkle)),
            topLeft = Offset(w * 0.32f, h * 0.28f),
            size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.26f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        // Top Loop cutout
        drawRoundRect(
            color = Color(0xFF08162A),
            topLeft = Offset(w * 0.38f, h * 0.34f),
            size = androidx.compose.ui.geometry.Size(w * 0.20f, h * 0.14f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Bottom Loop of B
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(deepNavy, primaryBlue)),
            topLeft = Offset(w * 0.32f, h * 0.54f),
            size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.28f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        // Bottom Loop cutout
        drawRoundRect(
            color = Color(0xFF08162A),
            topLeft = Offset(w * 0.38f, h * 0.60f),
            size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Center Gold Fastener
        drawRoundRect(
            color = goldAccent,
            topLeft = Offset(w * 0.44f, h * 0.48f),
            size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.10f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        // Star / Talent Sparkle Accent on top right
        val sparkleCenter = Offset(w * 0.80f, h * 0.22f)
        val sSize = w * 0.08f
        drawOval(
            color = cyanSparkle,
            topLeft = Offset(sparkleCenter.x - sSize * 0.3f, sparkleCenter.y - sSize),
            size = androidx.compose.ui.geometry.Size(sSize * 0.6f, sSize * 2f)
        )
        drawOval(
            color = cyanSparkle,
            topLeft = Offset(sparkleCenter.x - sSize, sparkleCenter.y - sSize * 0.3f),
            size = androidx.compose.ui.geometry.Size(sSize * 2f, sSize * 0.6f)
        )
    }
}
