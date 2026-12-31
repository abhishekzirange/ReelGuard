package com.reelguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.model.PermissionSnapshot
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.data.db.MonitoredAppEntity
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    permissions: PermissionSnapshot,
    monitoredApps: List<MonitoredAppEntity>,
    installedApps: List<Pair<String, String>>,
    dateCalc: DateResetCalculator,
    onOpenPermissions: () -> Unit,
    onOpenPinSecurity: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenStats: () -> Unit,
    onLoadInstalledApps: () -> Unit,
    onToggleMonitoredApp: (pkg: String, label: String, enabled: Boolean, isCustom: Boolean) -> Unit,
    onSetBaselineMinutes: (Int) -> Unit,
    onSetNotifications: (Boolean, Boolean, Boolean, Int, Boolean, Int, Int) -> Unit,
    onSetStrictForegroundMonitor: (Boolean) -> Unit,
    onSetFallbackWhenWeak: (Boolean) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onClearData: () -> Unit
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var exportedJson by remember { mutableStateOf<String?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showOemGuide by remember { mutableStateOf(false) }
    var showProPreview by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Settings & Permissions", style = MaterialTheme.typography.headlineMedium)
        Text("Pacehold · Hold your pace. Keep your day.", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(14.dp))
        // Honest One-Time Pro Preview Card (no Play Billing yet)
        RgCard(
            borderColor = RgColors.PurpleSoft.copy(alpha = 0.45f),
            backgroundColor = RgColors.SurfaceElevated,
            onClick = { showProPreview = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pacehold Pro (Coming Soon)", style = MaterialTheme.typography.titleMedium, color = RgColors.PurpleSoft)
                    Text("Permanent one-time unlock · Zero ads · No subscription", style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RgColors.TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        // Permission Status Card
        RgCard(onClick = onOpenPermissions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("System Permissions", style = MaterialTheme.typography.titleMedium)
                    Text("${permissions.grantedCount}/${permissions.totalCount} permissions granted", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (permissions.coreTrackingReady) "Ready" else "Incomplete",
                        color = if (permissions.coreTrackingReady) RgColors.AccentTeal else RgColors.WarningAmber,
                        backgroundColor = if (permissions.coreTrackingReady) RgColors.AccentTealDim else RgColors.WarningAmberDim
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RgColors.TextMuted)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        RgCard(onClick = onOpenPinSecurity) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("PIN & Discipline Lock", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (prefs.hasUserPin) "Protected · Locked mode: ${if (prefs.lockedModeEnabled) "ON" else "OFF"}" else "No PIN configured yet",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RgColors.TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        RgCard(onClick = { showOemGuide = true }) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("OEM Battery & Reliability Guide", style = MaterialTheme.typography.titleMedium)
                    Text("Xiaomi, Samsung, OnePlus, Oppo, Realme, Vivo steps", style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RgColors.TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenStreak, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Streak Calendar", color = RgColors.AccentTeal)
            }
            OutlinedButton(onClick = onOpenStats, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Weekly / Monthly", color = RgColors.AccentTeal)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("BASELINE COMPARISON")
        Spacer(Modifier.height(6.dp))
        RgCard {
            Text(
                "Previous daily average: ${dateCalc.formatMinutesCompact(prefs.baselineDailyMinutes)}",
                style = MaterialTheme.typography.titleMedium
            )
            Text("Used to calculate your \"Time Saved\" metric.", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = prefs.baselineDailyMinutes.toFloat(),
                onValueChange = { onSetBaselineMinutes(((it / 15f).toInt() * 15).coerceIn(60, 720)) },
                valueRange = 60f..720f
            )
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("NOTIFICATIONS & REMINDERS")
        Spacer(Modifier.height(6.dp))
        RgCard {
            SwitchRow("Threshold warnings (75% / 90%)", prefs.notificationsWarningsEnabled) {
                onSetNotifications(it, prefs.notificationsLimitReachedEnabled, prefs.notificationsScrollReminderEnabled, prefs.scrollReminderIntervalMinutes, prefs.notificationsDailySummaryEnabled, prefs.dailySummaryHour, prefs.dailySummaryMinute)
            }
            SwitchRow("Limit reached alert", prefs.notificationsLimitReachedEnabled) {
                onSetNotifications(prefs.notificationsWarningsEnabled, it, prefs.notificationsScrollReminderEnabled, prefs.scrollReminderIntervalMinutes, prefs.notificationsDailySummaryEnabled, prefs.dailySummaryHour, prefs.dailySummaryMinute)
            }
            SwitchRow("Scrolling break reminder", prefs.notificationsScrollReminderEnabled) {
                onSetNotifications(prefs.notificationsWarningsEnabled, prefs.notificationsLimitReachedEnabled, it, prefs.scrollReminderIntervalMinutes, prefs.notificationsDailySummaryEnabled, prefs.dailySummaryHour, prefs.dailySummaryMinute)
            }
            if (prefs.notificationsScrollReminderEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    listOf(5, 10, 15, 20).forEach { m ->
                        FilterChip(
                            selected = prefs.scrollReminderIntervalMinutes == m,
                            onClick = { onSetNotifications(prefs.notificationsWarningsEnabled, prefs.notificationsLimitReachedEnabled, true, m, prefs.notificationsDailySummaryEnabled, prefs.dailySummaryHour, prefs.dailySummaryMinute) },
                            label = { Text("${m}m") }
                        )
                    }
                }
            }
            SwitchRow("Daily discipline summary (${"%02d:%02d".format(prefs.dailySummaryHour, prefs.dailySummaryMinute)})", prefs.notificationsDailySummaryEnabled) {
                onSetNotifications(prefs.notificationsWarningsEnabled, prefs.notificationsLimitReachedEnabled, prefs.notificationsScrollReminderEnabled, prefs.scrollReminderIntervalMinutes, it, prefs.dailySummaryHour, prefs.dailySummaryMinute)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("MONITORING & FALLBACK")
        Spacer(Modifier.height(6.dp))
        RgCard {
            SwitchRow(
                "Optional foreground monitor (60s sync)",
                prefs.strictForegroundMonitorEnabled,
                subtitle = "Keep off for lowest battery use; turn on only if your OEM kills background usage tracking."
            ) { onSetStrictForegroundMonitor(it) }
            SwitchRow(
                "Fallback to whole-app blocking",
                prefs.fallbackWhenDetectionWeak,
                subtitle = "Enable if an Instagram or YouTube update prevents reliable Shorts/Reels screen detection."
            ) { onSetFallbackWhenWeak(it) }
        }
        Spacer(Modifier.height(10.dp))
        RgCard(
            backgroundColor = if (permissions.isLiteEdition || !permissions.hasAccessibility) RgColors.AccentTealDim else RgColors.WarningAmberDim,
            borderColor = if (permissions.isLiteEdition || !permissions.hasAccessibility) RgColors.AccentTeal.copy(alpha = 0.4f) else RgColors.WarningAmber.copy(alpha = 0.45f)
        ) {
            if (permissions.isLiteEdition) {
                Text("UPI / Google Pay Safe (Lite Edition)", style = MaterialTheme.typography.titleMedium, color = RgColors.AccentTeal)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pacehold Lite excludes AccessibilityService completely, so it will not trigger Google Pay or banking app payment blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            } else {
                Text(
                    if (permissions.hasAccessibility) "UPI / Google Pay Notice (Accessibility ON)" else "UPI / Google Pay Safe (Accessibility OFF)",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (permissions.hasAccessibility) RgColors.WarningAmber else RgColors.AccentTeal
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Major UPI and banking apps are permanently exempted. However, if Google Pay shows \"Payments blocked for safety\" for a sideloaded/unverified Accessibility Service, turn Pacehold Accessibility OFF and restart your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { context.startActivity(PermissionHelper.accessibilityIntent()) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (permissions.hasAccessibility) "Manage / Turn Off Accessibility" else "Open Accessibility Settings",
                        color = RgColors.TextPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("MONITORED SOCIAL APPS (${monitoredApps.count { it.enabled }})")
        Spacer(Modifier.height(6.dp))
        RgCard {
            monitoredApps.take(8).forEach { app ->
                SwitchRow(app.appLabel, app.enabled) { checked ->
                    onToggleMonitoredApp(app.packageName, app.appLabel, checked, app.isCustom)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    onLoadInstalledApps()
                    showAppPicker = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Installed App to Monitor", color = RgColors.AccentTeal)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("PRIVACY & DATA")
        Spacer(Modifier.height(6.dp))
        RgCard(onClick = { showPrivacyDialog = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = RgColors.AccentTeal)
                Spacer(Modifier.padding(start = 10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy Guarantee (Offline-Only)", style = MaterialTheme.typography.titleMedium)
                    Text("Zero internet permission · Zero cloud sync · Zero analytics SDKs", style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RgColors.TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { onExportJson { exportedJson = it } },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Export JSON", color = RgColors.TextPrimary)
            }
            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Clear Data", color = RgColors.DangerRose)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = RgColors.Surface,
            title = { Text("Pacehold Privacy") },
            text = {
                Text(
                    "• Pacehold does NOT request the INTERNET permission.\n" +
                        "• All app usage, Shorts/Reels session estimates, limits, and events are stored exclusively inside a local Room database on your device.\n" +
                        "• Your PIN is salted with PBKDF2-HMAC-SHA256 and encrypted using the hardware-backed Android Keystore.\n" +
                        "• Automatic Android cloud backups are disabled for Pacehold data.\n" +
                        "• Emergency calling and core system apps are permanently exempted from blocking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Got it", color = RgColors.AccentTeal)
                }
            }
        )
    }

    if (showOemGuide) {
        OemBatteryGuideDialog(onDismiss = { showOemGuide = false })
    }

    if (showProPreview) {
        AlertDialog(
            onDismissRequest = { showProPreview = false },
            containerColor = RgColors.Surface,
            title = { Text("Pacehold Pro · One-Time Unlock") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Free Forever",
                        style = MaterialTheme.typography.labelLarge,
                        color = RgColors.AccentTeal
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "• Full offline UsageStats tracking & app opens\n" +
                            "• Up to 3 active limit rules\n" +
                            "• Standard Primary PIN & cooldown interruption\n" +
                            "• Today's dashboard, 7-day history & streak\n" +
                            "• Zero ads & zero internet permission",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Pacehold Pro (Planned — Permanent One-Time Purchase)",
                        style = MaterialTheme.typography.labelLarge,
                        color = RgColors.PurpleSoft
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "• Unlimited rules & custom monitored apps\n" +
                            "• Weekday vs. weekend schedules\n" +
                            "• Trusted Person's PIN & Locked Mode\n" +
                            "• 30-day analytics & JSON backup/restore\n" +
                            "• Future focus schedules, widgets & Light theme",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Planned Pricing (no subscription, no ads):\n" +
                            "India: ₹199 launch · ₹299 standard\n" +
                            "Global: $4.99 launch · $7.99 standard\n\n" +
                            "Preview only — Google Play Billing is not enabled in this build while we gather beta feedback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showProPreview = false }) {
                    Text("Close Preview", color = RgColors.AccentTeal, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = RgColors.Surface,
            title = { Text("Clear Local History?") },
            text = { Text("This deletes tracked usage history, Shorts/Reels logs, and restriction events from this device. Your rules and PIN remain intact.") },
            confirmButton = {
                TextButton(onClick = { onClearData(); showClearConfirm = false }) {
                    Text("Clear", color = RgColors.DangerRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = RgColors.TextSecondary)
                }
            }
        )
    }

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJson = null },
            containerColor = RgColors.Surface,
            title = { Text("Local JSON Snapshot") },
            text = {
                Text(
                    json.take(1200) + if (json.length > 1200) "\n…" else "",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { exportedJson = null }) {
                    Text("Close", color = RgColors.AccentTeal)
                }
            }
        )
    }

    if (showAppPicker) {
        val existingPkgs = monitoredApps.map { it.packageName }.toSet()
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            containerColor = RgColors.Surface,
            title = { Text("Add App to Social Limit") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (installedApps.isEmpty()) {
                        Text("No additional launchable apps discovered.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        installedApps.take(40).forEach { (pkg, label) ->
                            val isMonitored = pkg in existingPkgs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(
                                    onClick = {
                                        onToggleMonitoredApp(pkg, label, !isMonitored, true)
                                        showAppPicker = false
                                    }
                                ) {
                                    Text(if (isMonitored) "Added" else "Add", color = RgColors.AccentTeal, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text("Done", color = RgColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = RgColors.TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
