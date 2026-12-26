package com.tnblogspud.com.ui.theme

import androidx.compose.runtime.compositionLocalOf

/**
 * Encapsulates the runtime light/dark theme preference and toggle callback.
 */
data class ThemeState(
    val isDark: Boolean,
    val onToggleTheme: () -> Unit
)

/**
 * CompositionLocal to expose theme state and toggle handler across the UI hierarchy.
 */
val LocalThemeState = compositionLocalOf<ThemeState?> { null }
