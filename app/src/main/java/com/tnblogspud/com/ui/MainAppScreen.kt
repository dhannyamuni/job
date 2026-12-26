package com.tnblogspud.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tnblogspud.com.ui.components.AdMobBannerView
import com.tnblogspud.com.ui.components.BlogspudBrandLogo
import com.tnblogspud.com.ui.screens.AboutScreen
import com.tnblogspud.com.ui.screens.ApplyJobScreen
import com.tnblogspud.com.ui.screens.AuthScreen
import com.tnblogspud.com.ui.screens.BookmarksScreen
import com.tnblogspud.com.ui.screens.CandidateDetailScreen
import com.tnblogspud.com.ui.screens.CandidatesScreen
import com.tnblogspud.com.ui.screens.EmployerDetailScreen
import com.tnblogspud.com.ui.screens.EmployersScreen
import com.tnblogspud.com.ui.screens.HomeScreen
import com.tnblogspud.com.ui.screens.JobDetailScreen
import com.tnblogspud.com.ui.screens.JobsScreen
import com.tnblogspud.com.ui.screens.MyActivityScreen
import com.tnblogspud.com.ui.screens.NotificationsScreen
import com.tnblogspud.com.ui.screens.PremiumScreen
import com.tnblogspud.com.ui.screens.PrivacyPolicyScreen
import com.tnblogspud.com.ui.screens.ProfileScreen
import com.tnblogspud.com.ui.screens.SettingsScreen
import com.tnblogspud.com.ui.screens.TermsAndConditionsScreen
import com.tnblogspud.com.ui.theme.ActionGreen
import com.tnblogspud.com.ui.theme.NavyPrimary
import com.tnblogspud.com.ui.theme.PureWhite
import com.tnblogspud.com.util.AdMobConfig
import kotlinx.coroutines.launch

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    data object Home : BottomNavItem(
        route = "home_tab",
        title = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_tab"
    )

    data object AllJobs : BottomNavItem(
        route = "all_jobs_tab",
        title = "All Jobs",
        selectedIcon = Icons.Filled.Work,
        unselectedIcon = Icons.Outlined.WorkOutline,
        testTag = "nav_all_jobs_tab"
    )

    data object SavedJobs : BottomNavItem(
        route = "saved_tab",
        title = "Saved Jobs",
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved_jobs_tab"
    )

    data object MyActivity : BottomNavItem(
        route = "my_activity_tab",
        title = "My Activity",
        selectedIcon = Icons.AutoMirrored.Filled.Assignment,
        unselectedIcon = Icons.AutoMirrored.Outlined.Assignment,
        testTag = "nav_my_activity_tab"
    )

    data object Profile : BottomNavItem(
        route = "profile_tab",
        title = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile_tab"
    )
}

@Composable
fun MainAppScreen(
    viewModel: BlogspudViewModel = viewModel(),
    initialRoute: String? = null,
    onRouteHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Handle deep navigation from FCM / Push Notification clicks
    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank()) {
            navController.navigate(initialRoute) {
                launchSingleTop = true
            }
            onRouteHandled()
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val userAccount by viewModel.userAccount.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val unreadNotifs = notifications.count { !it.isRead }

    // Five core bottom navigation items: Home | All Jobs | Saved Jobs | My Activity | Profile
    val navItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.AllJobs,
        BottomNavItem.SavedJobs,
        BottomNavItem.MyActivity,
        BottomNavItem.Profile
    )

    val isTopLevelRoute = navItems.any { it.route == currentRoute }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevelRoute,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxSize()
                    .testTag("mobile_navigation_drawer"),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    // Drawer Header with Logo & Brand Information
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        BlogspudBrandLogo(
                            size = 44.dp,
                            modifier = Modifier.testTag("drawer_brand_logo")
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "BlogSpud Job Portal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Connecting Employers with the Right Talent",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.primary,
                                lineHeight = 14.sp
                            )
                            Text(
                                text = "blogspud.com",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // MOBILE MENU – FINAL ORDER
                    // 1. Home
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == BottomNavItem.Home.route) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == BottomNavItem.Home.route,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(BottomNavItem.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_home"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 2. Find Jobs
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == BottomNavItem.AllJobs.route) Icons.Filled.Work else Icons.Outlined.WorkOutline,
                                contentDescription = "Find Jobs"
                            )
                        },
                        label = { Text("All Jobs", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == BottomNavItem.AllJobs.route,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(BottomNavItem.AllJobs.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_find_jobs"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 3. My Activity
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == BottomNavItem.MyActivity.route) Icons.AutoMirrored.Filled.Assignment else Icons.AutoMirrored.Outlined.Assignment,
                                contentDescription = "My Activity"
                            )
                        },
                        label = { Text("My Activity", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == BottomNavItem.MyActivity.route,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(BottomNavItem.MyActivity.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_my_activity"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // 4. My Profile / Account
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == "auth") Icons.Filled.Person else Icons.Outlined.Person,
                                contentDescription = "Account"
                            )
                        },
                        label = {
                            Text(
                                text = if (userAccount.isLoggedIn) "My Profile (${userAccount.name.take(12)})" else "Login / Register",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        selected = currentRoute == "auth",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("auth") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_auth"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 4. Notifications (with unread counter)
                    NavigationDrawerItem(
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifs > 0) {
                                        Badge { Text(unreadNotifs.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentRoute == "notifications") Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        },
                        label = { Text("Notifications", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == "notifications",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("notifications") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_notifications"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 5. User Settings
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == "settings") Icons.Filled.Settings else Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        },
                        label = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == "settings",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("settings") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_settings"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // 6. Terms & Conditions
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = "Terms & Conditions"
                            )
                        },
                        label = { Text("Terms & Conditions", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == "terms_and_conditions",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("terms_and_conditions") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_terms"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 7. Privacy Policy
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Privacy Policy"
                            )
                        },
                        label = { Text("Privacy Policy", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == "privacy_policy",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("privacy_policy") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_privacy"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    // 8. About
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == "about") Icons.Filled.Info else Icons.Outlined.Info,
                                contentDescription = "About"
                            )
                        },
                        label = { Text("About", fontWeight = FontWeight.SemiBold) },
                        selected = currentRoute == "about",
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate("about") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("menu_item_about"),
                        shape = RoundedCornerShape(0.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // Professional Corporate Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "BlogSpud Job Portal",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Connecting Employers with the Right Talent",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "© 2026 BlogSpud. All rights reserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "This is an automated platform from BlogSpud Job Portal.\nVisit: blogspud.com",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (isTopLevelRoute) {
                    NavigationBar(
                        containerColor = NavyPrimary,
                        tonalElevation = 8.dp,
                        modifier = Modifier.testTag("bottom_navigation_bar")
                    ) {
                        navItems.forEach { item ->
                            val isSelected = currentRoute == item.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (currentRoute != item.route) {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF60A5FA),
                                    selectedTextColor = Color(0xFF60A5FA),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8),
                                    indicatorColor = Color(0xFF1E3A5F)
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = BottomNavItem.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                // 1. Home Tab ("Apply to These Jobs", Top 5 recommended, Categories, Banner)
                composable(BottomNavItem.Home.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToJob = { id ->
                            navController.navigate("job_detail/$id")
                        },
                        onViewAllJobs = {
                            navController.navigate(BottomNavItem.AllJobs.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNotificationsClick = { navController.navigate("notifications") },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 2. All Jobs Tab (Full searchable listing with filters & pagination)
                composable(BottomNavItem.AllJobs.route) {
                    JobsScreen(
                        viewModel = viewModel,
                        onNavigateToJob = { id ->
                            navController.navigate("job_detail/$id")
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onNotificationsClick = { navController.navigate("notifications") }
                    )
                }

                // 3. My Activity Tab (Applied Jobs & Saved Jobs)
                composable(BottomNavItem.MyActivity.route) {
                    MyActivityScreen(
                        viewModel = viewModel,
                        onNavigateToJob = { id ->
                            navController.navigate("job_detail/$id")
                        },
                        onBrowseJobs = {
                            navController.navigate(BottomNavItem.AllJobs.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 4. Premium Screen (BlogSpud Premium placement services & HR Fast-Track)
                composable("premium_tab") {
                    PremiumScreen(
                        viewModel = viewModel,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 5. Profile Screen (Candidate profile, settings, credentials, logout)
                composable("profile_tab") {
                    ProfileScreen(
                        viewModel = viewModel,
                        onNavigateToAuth = { navController.navigate("auth") },
                        onNavigateToSettings = { navController.navigate("settings") },
                        onNavigateToTerms = { navController.navigate("terms_and_conditions") },
                        onNavigateToPrivacy = { navController.navigate("privacy_policy") },
                        onNavigateToAbout = { navController.navigate("about") },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        viewModel = viewModel,
                        onNavigateToAuth = { navController.navigate("auth") },
                        onNavigateToSettings = { navController.navigate("settings") },
                        onNavigateToTerms = { navController.navigate("terms_and_conditions") },
                        onNavigateToPrivacy = { navController.navigate("privacy_policy") },
                        onNavigateToAbout = { navController.navigate("about") },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // Legacy alias for jobs_tab
                composable("jobs_tab") {
                    JobsScreen(
                        viewModel = viewModel,
                        onNavigateToJob = { id ->
                            navController.navigate("job_detail/$id")
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onNotificationsClick = { navController.navigate("notifications") }
                    )
                }

                // 2. Employers Tab (https://blogspud.com/wp-json/wp/v2/employer)
                composable("employers_tab") {
                    EmployersScreen(
                        viewModel = viewModel,
                        onNavigateToEmployer = { id ->
                            navController.navigate("employer_detail/$id")
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 3. Candidates Tab (https://blogspud.com/wp-json/wp/v2/candidate)
                composable("candidates_tab") {
                    CandidatesScreen(
                        viewModel = viewModel,
                        onNavigateToCandidate = { id ->
                            navController.navigate("candidate_detail/$id")
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 4. Saved Tab (Room Bookmarks)
                composable("saved_tab") {
                    BookmarksScreen(
                        viewModel = viewModel,
                        onNavigateToJob = { id ->
                            navController.navigate("job_detail/$id")
                        },
                        onNavigateToEmployer = { id ->
                            navController.navigate("employer_detail/$id")
                        },
                        onNavigateToCandidate = { id ->
                            navController.navigate("candidate_detail/$id")
                        },
                        onBrowseJobs = {
                            navController.navigate(BottomNavItem.AllJobs.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }

                // 5. Terms & Conditions Destination
                composable("terms_and_conditions") {
                    TermsAndConditionsScreen(
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // 6. Privacy Policy Destination
                composable("privacy_policy") {
                    PrivacyPolicyScreen(
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // 7. About Destination
                composable("about") {
                    AboutScreen(
                        onBackClick = { navController.popBackStack() },
                        onNavigateToTerms = { navController.navigate("terms_and_conditions") },
                        onNavigateToPrivacy = { navController.navigate("privacy_policy") }
                    )
                }

                // Job Detail Destination
                composable(
                    route = "job_detail/{jobId}",
                    arguments = listOf(
                        navArgument("jobId") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getLong("jobId") ?: 0L
                    JobDetailScreen(
                        jobId = jobId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToApply = { id -> navController.navigate("apply_job/$id") }
                    )
                }

                // Employer Detail Destination
                composable(
                    route = "employer_detail/{employerId}",
                    arguments = listOf(
                        navArgument("employerId") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val employerId = backStackEntry.arguments?.getLong("employerId") ?: 0L
                    EmployerDetailScreen(
                        employerId = employerId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // Candidate Detail Destination
                composable(
                    route = "candidate_detail/{candidateId}",
                    arguments = listOf(
                        navArgument("candidateId") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val candidateId = backStackEntry.arguments?.getLong("candidateId") ?: 0L
                    CandidateDetailScreen(
                        candidateId = candidateId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // 8. Authentication (Login & Register / Profile)
                composable("auth") {
                    AuthScreen(
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // 9. Notifications & Job Alerts
                composable("notifications") {
                    NotificationsScreen(
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToJob = { id -> navController.navigate("job_detail/$id") }
                    )
                }

                // 10. User Settings & Preferences
                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToAuth = { navController.navigate("auth") },
                        onNavigateToTerms = { navController.navigate("terms_and_conditions") },
                        onNavigateToPrivacy = { navController.navigate("privacy_policy") },
                        onNavigateToAbout = { navController.navigate("about") }
                    )
                }

                // 11. Apply for Job Screen
                composable(
                    route = "apply_job/{jobId}",
                    arguments = listOf(
                        navArgument("jobId") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getLong("jobId") ?: 0L
                    ApplyJobScreen(
                        jobId = jobId,
                        viewModel = viewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
