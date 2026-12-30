package com.reelguard.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reelguard.app.ui.MainViewModel
import com.reelguard.app.ui.screens.AppAnalyticsScreen
import com.reelguard.app.ui.screens.DashboardScreen
import com.reelguard.app.ui.screens.LimitsConfigScreen
import com.reelguard.app.ui.screens.OnboardingScreen
import com.reelguard.app.ui.screens.PermissionWizardScreen
import com.reelguard.app.ui.screens.PinSecurityScreen
import com.reelguard.app.ui.screens.SettingsScreen
import com.reelguard.app.ui.screens.ShortsTrackingScreen
import com.reelguard.app.ui.screens.StatisticsScreen
import com.reelguard.app.ui.screens.StreakScreen
import com.reelguard.app.ui.screens.UsageHistoryScreen
import com.reelguard.app.ui.theme.RgColors

object Routes {
    const val ONBOARDING = "onboarding"
    const val PERMISSIONS = "permissions"
    const val DASHBOARD = "dashboard"
    const val ANALYTICS = "analytics"
    const val SHORTS_TRACKING = "shorts_tracking"
    const val LIMITS = "limits"
    const val PIN_SECURITY = "pin_security"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val STREAK = "streak"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.DASHBOARD, "Home", Icons.Default.Dashboard),
    BottomNavTab(Routes.ANALYTICS, "Usage", Icons.Default.BarChart),
    BottomNavTab(Routes.LIMITS, "Limits", Icons.Default.Tune),
    BottomNavTab(Routes.HISTORY, "History", Icons.Default.History),
    BottomNavTab(Routes.SETTINGS, "Settings", Icons.Default.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelGuardRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.prefs.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val dayState by viewModel.dayState.collectAsState()
    val rules by viewModel.rules.collectAsState()
    val monitoredApps by viewModel.monitoredApps.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val events by viewModel.recentEvents.collectAsState()
    val shortSessions by viewModel.recentShortSessions.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val streak by viewModel.streakSummary.collectAsState()
    val toast by viewModel.toastMessage.collectAsState()

    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            viewModel.clearToast()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }
    val showBackTopBar = currentRoute in setOf(
        Routes.SHORTS_TRACKING,
        Routes.PIN_SECURITY,
        Routes.STATS,
        Routes.STREAK,
        Routes.PERMISSIONS
    ) && prefs.onboardingCompleted

    val startDestination = if (prefs.onboardingCompleted) Routes.DASHBOARD else Routes.ONBOARDING

    Scaffold(
        containerColor = RgColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showBackTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            when (currentRoute) {
                                Routes.SHORTS_TRACKING -> "Shorts & Reels"
                                Routes.PIN_SECURITY -> "Security"
                                Routes.STATS -> "Statistics"
                                Routes.STREAK -> "Discipline Streak"
                                Routes.PERMISSIONS -> "Permissions"
                                else -> "Pacehold"
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = RgColors.Background,
                        titleContentColor = RgColors.TextPrimary,
                        navigationIconContentColor = RgColors.TextPrimary
                    )
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = RgColors.Surface,
                    contentColor = RgColors.TextPrimary
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RgColors.AccentTeal,
                                selectedTextColor = RgColors.AccentTeal,
                                indicatorColor = RgColors.AccentTealDim,
                                unselectedIconColor = RgColors.TextMuted,
                                unselectedTextColor = RgColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onGetStarted = { navController.navigate(Routes.PERMISSIONS) },
                    onSetupPinFirst = { navController.navigate(Routes.PIN_SECURITY) }
                )
            }
            composable(Routes.PERMISSIONS) {
                PermissionWizardScreen(
                    permissions = permissions,
                    accessibilityDisclosureAccepted = prefs.accessibilityDisclosureAccepted,
                    onAcceptAccessibilityDisclosure = { viewModel.setAccessibilityDisclosureAccepted(true) },
                    onRefresh = { viewModel.refreshAll() },
                    onContinueToDashboard = {
                        viewModel.completeOnboarding()
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    dayState = dayState,
                    permissions = permissions,
                    streak = streak,
                    dateCalc = viewModel.dateCalc,
                    onRefresh = { viewModel.refreshAll() },
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onOpenShortsTracking = { navController.navigate(Routes.SHORTS_TRACKING) },
                    onOpenStreak = { navController.navigate(Routes.STREAK) },
                    onOpenStats = { navController.navigate(Routes.STATS) },
                    onOpenLimits = { navController.navigate(Routes.LIMITS) },
                    onResumeBlocking = { viewModel.resumeBlockingNow() }
                )
            }
            composable(Routes.ANALYTICS) {
                AppAnalyticsScreen(
                    dayState = dayState,
                    dateCalc = viewModel.dateCalc,
                    onOpenShortsTracking = { navController.navigate(Routes.SHORTS_TRACKING) },
                    onOpenStats = { navController.navigate(Routes.STATS) }
                )
            }
            composable(Routes.SHORTS_TRACKING) {
                ShortsTrackingScreen(
                    dayState = dayState,
                    recentSessions = shortSessions,
                    dateCalc = viewModel.dateCalc,
                    onAddManualLog = { pkg, mins, vids -> viewModel.addManualShortVideoLog(pkg, mins, vids) },
                    onDeleteSession = { viewModel.deleteShortVideoSession(it) }
                )
            }
            composable(Routes.LIMITS) {
                LimitsConfigScreen(
                    rules = rules,
                    prefs = prefs,
                    dateCalc = viewModel.dateCalc,
                    onUpdateRule = { viewModel.updateRule(it) },
                    onSetResetTime = { h, m -> viewModel.setResetTime(h, m) },
                    onPauseBlocking = { viewModel.pauseBlockingForMinutes(it) },
                    onResumeBlocking = { viewModel.resumeBlockingNow() },
                    onVerifyPin = { pin, cb -> viewModel.verifySettingsPin(pin, cb) }
                )
            }
            composable(Routes.PIN_SECURITY) {
                PinSecurityScreen(
                    prefs = prefs,
                    onSetUserPin = { pin, cb -> viewModel.setUserPin(pin, cb) },
                    onSetTrustedPin = { pin, cb -> viewModel.setTrustedPin(pin, cb) },
                    onRemoveTrustedPin = { viewModel.removeTrustedPin() },
                    onSetLockedMode = { viewModel.setLockedMode(it) },
                    onSetOverridePolicy = { cd, g, max -> viewModel.setOverridePolicy(cd, g, max) },
                    onVerifySettingsPin = { pin, cb -> viewModel.verifySettingsPin(pin, cb) }
                )
            }
            composable(Routes.HISTORY) {
                UsageHistoryScreen(
                    events = events,
                    snapshots = snapshots,
                    dateCalc = viewModel.dateCalc,
                    estSavedMinMinutes = prefs.estSavedMinMinutes,
                    estSavedMaxMinutes = prefs.estSavedMaxMinutes,
                    onChangeEstRange = { lo, hi -> viewModel.setEstimatedSessionRange(lo, hi) }
                )
            }
            composable(Routes.STATS) {
                StatisticsScreen(
                    snapshots = snapshots,
                    prefs = prefs,
                    dateCalc = viewModel.dateCalc
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    permissions = permissions,
                    monitoredApps = monitoredApps,
                    installedApps = installedApps,
                    dateCalc = viewModel.dateCalc,
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onOpenPinSecurity = { navController.navigate(Routes.PIN_SECURITY) },
                    onOpenStreak = { navController.navigate(Routes.STREAK) },
                    onOpenStats = { navController.navigate(Routes.STATS) },
                    onLoadInstalledApps = { viewModel.loadInstalledApps() },
                    onToggleMonitoredApp = { pkg, label, enabled, isCustom ->
                        viewModel.toggleMonitoredApp(pkg, label, enabled, isCustom)
                    },
                    onSetBaselineMinutes = { viewModel.setBaselineMinutes(it) },
                    onSetNotifications = { w, l, s, si, d, dh, dm ->
                        viewModel.setNotificationSettings(w, l, s, si, d, dh, dm)
                    },
                    onSetStrictForegroundMonitor = { viewModel.setStrictForegroundMonitor(it) },
                    onSetFallbackWhenWeak = { viewModel.setFallbackWhenDetectionWeak(it) },
                    onExportJson = { cb -> viewModel.exportJson(cb) },
                    onClearData = { viewModel.clearAllData() }
                )
            }
            composable(Routes.STREAK) {
                StreakScreen(
                    streak = streak,
                    dateCalc = viewModel.dateCalc
                )
            }
        }
    }
}
