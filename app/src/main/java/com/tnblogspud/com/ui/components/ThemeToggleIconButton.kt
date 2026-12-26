package com.tnblogspud.com.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Accessible Light / Dark Mode Theme Toggle Button for the Global Header Navigation.
 *
 * Provides:
 * - High-contrast visual cues (Sun / Moon)
 * - Clear accessibility TalkBack description
 * - Minimum 48dp touch target via M3 IconButton
 * - Smooth icon transition animation
 */
@Composable
fun ThemeToggleIconButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode"

    val iconColor = if (isDark) {
        Color(0xFFFFC107) // Warm Golden Sun
    } else {
        Color(0xFF1E3A8A) // Deep Navy Moon
    }

    val containerBg = if (isDark) {
        Color(0xFF1E293B).copy(alpha = 0.9f)
    } else {
        Color(0xFFE2E8F0).copy(alpha = 0.8f)
    }

    val borderColor = if (isDark) {
        Color(0xFFFFC107).copy(alpha = 0.35f)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.45f)
    }

    IconButton(
        onClick = onToggle,
        modifier = modifier.testTag("theme_toggle_button")
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(containerBg)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isDark,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.82f)) togetherWith
                            (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.82f))
                },
                label = "ThemeToggleIconTransition"
            ) { dark ->
                Icon(
                    imageVector = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = description,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

