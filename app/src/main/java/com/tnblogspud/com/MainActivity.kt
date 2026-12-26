package com.tnblogspud.com

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tnblogspud.com.ui.BlogspudViewModel
import com.tnblogspud.com.ui.MainAppScreen
import com.tnblogspud.com.ui.screens.BlogspudSplashScreen
import com.tnblogspud.com.ui.theme.BlogspudTheme
import com.tnblogspud.com.ui.theme.LocalThemeState
import com.tnblogspud.com.ui.theme.ThemeState
import com.tnblogspud.com.util.NotificationHelper

class MainActivity : ComponentActivity() {

    private var pendingNotificationRoute by mutableStateOf<String?>(null)

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                android.util.Log.d("MainActivity", "POST_NOTIFICATIONS permission granted")
            } else {
                android.util.Log.w("MainActivity", "POST_NOTIFICATIONS permission denied by user")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )

        // Request runtime notification permission on Android 13+ (API 33+)
        requestNotificationPermissionIfNeeded()

        // Handle notification click from launch intent
        handleNotificationIntent(intent)

        setContent {
            val viewModel: BlogspudViewModel = viewModel()
            val userDarkPref by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = userDarkPref ?: systemDark

            CompositionLocalProvider(
                LocalThemeState provides ThemeState(
                    isDark = isDark,
                    onToggleTheme = { viewModel.toggleDarkTheme(isDark) }
                )
            ) {
                BlogspudTheme(darkTheme = isDark) {
                    var showSplash by rememberSaveable { mutableStateOf(pendingNotificationRoute == null) }

                    AnimatedContent(
                        targetState = showSplash,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(400)) togetherWith
                                    fadeOut(animationSpec = tween(400))
                        },
                        label = "BlogspudSplashTransition"
                    ) { isSplash ->
                        if (isSplash) {
                            BlogspudSplashScreen(
                                onAnimationFinished = {
                                    showSplash = false
                                }
                            )
                        } else {
                            MainAppScreen(
                                viewModel = viewModel,
                                initialRoute = pendingNotificationRoute,
                                onRouteHandled = {
                                    pendingNotificationRoute = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    companion object {
        private val ALLOWED_STATIC_ROUTES = setOf(
            "home_tab",
            "all_jobs_tab",
            "saved_tab",
            "my_activity_tab",
            "premium_tab",
            "profile_tab",
            "profile",
            "jobs_tab",
            "employers_tab",
            "candidates_tab",
            "notifications",
            "settings",
            "terms_and_conditions",
            "privacy_policy",
            "about",
            "auth"
        )

        private val DYNAMIC_ROUTE_REGEX = Regex("^(job_detail|employer_detail|candidate_detail|apply_job)/[1-9][0-9]*$")

        internal fun isAllowedNavigationRoute(route: String?): Boolean {
            if (route.isNullOrBlank()) return false
            val trimmed = route.trim()
            return trimmed in ALLOWED_STATIC_ROUTES || DYNAMIC_ROUTE_REGEX.matches(trimmed)
        }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val route = intent.getStringExtra(NotificationHelper.EXTRA_ROUTE)?.trim()
        val jobId = intent.getLongExtra(NotificationHelper.EXTRA_JOB_ID, -1L)
        if (isAllowedNavigationRoute(route)) {
            pendingNotificationRoute = route
        } else if (jobId > 0) {
            pendingNotificationRoute = "job_detail/$jobId"
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
