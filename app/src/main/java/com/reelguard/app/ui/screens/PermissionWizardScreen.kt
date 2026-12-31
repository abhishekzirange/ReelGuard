package com.reelguard.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reelguard.app.core.model.PermissionSnapshot
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.RgLinearProgress
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

@Composable
fun PermissionWizardScreen(
    permissions: PermissionSnapshot,
    accessibilityDisclosureAccepted: Boolean,
    onAcceptAccessibilityDisclosure: () -> Unit,
    onRefresh: () -> Unit,
    onContinueToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var showOemBatteryGuide by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Permission Setup", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Pacehold explains every sensitive permission clearly before requesting it. All tracking stays strictly offline on your device.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "${permissions.grantedCount} of ${permissions.totalCount} granted",
                style = MaterialTheme.typography.labelLarge,
                color = RgColors.AccentTeal
            )
            Spacer(Modifier.width(12.dp))
            RgLinearProgress(
                progress = permissions.grantedCount.toFloat() / permissions.totalCount.toFloat(),
                color = RgColors.AccentTeal,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(18.dp))
        PermissionItemCard(
            icon = Icons.Default.BarChart,
            title = "Usage Access (Required)",
            why = "Reads real foreground app durations and app opening counts via UsageStatsManager. Without it, Pacehold cannot calculate screen time totals.",
            granted = permissions.hasUsageStats,
            actionLabel = "Grant Usage Access",
            onAction = { context.startActivity(PermissionHelper.usageAccessIntent()) }
        )

        if (!permissions.isLiteEdition) {
            Spacer(Modifier.height(12.dp))
            PermissionItemCard(
                icon = Icons.Default.AccessibilityNew,
                title = "AccessibilityService API (Blocking & Reels)",
                why = "Detects foreground app transitions and supported short-video screen signals strictly on-device to estimate sessions and enforce your limits. Requires explicit disclosure consent first.",
                granted = permissions.hasAccessibility,
                actionLabel = if (accessibilityDisclosureAccepted) "Open Accessibility Settings" else "Review Disclosure & Enable",
                onAction = { showAccessibilityDisclosure = true }
            )
            Spacer(Modifier.height(8.dp))
            RgCard(backgroundColor = RgColors.WarningAmberDim, borderColor = RgColors.WarningAmber.copy(alpha = 0.45f)) {
                Text(
                    "UPI / Google Pay notice (India): Pacehold never reads or blocks payment apps, but Google Pay & some banking apps block payments when an unverified or sideloaded Accessibility Service is turned on. If a payment is blocked, turn Pacehold Accessibility OFF and restart your phone — or use Pacehold Lite for zero Accessibility permissions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextPrimary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        PermissionItemCard(
            icon = Icons.Default.NotificationsActive,
            title = "Notifications (Recommended)",
            why = "Sends 75%/90% threshold warnings, gentle scrolling break reminders, and your daily discipline summary.",
            granted = permissions.hasNotifications,
            actionLabel = "Allow Notifications",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(PermissionHelper.notificationSettingsIntent(context))
                }
            }
        )

        if (!permissions.isLiteEdition) {
            Spacer(Modifier.height(12.dp))
            PermissionItemCard(
                icon = Icons.Default.Layers,
                title = "Display Over Other Apps (Optional Fallback)",
                why = "Provides a lightweight overlay banner backup on devices that delay full-screen restriction launches.",
                granted = permissions.hasOverlay,
                actionLabel = "Allow Overlay",
                onAction = { context.startActivity(PermissionHelper.overlayIntent(context)) }
            )
        }

        Spacer(Modifier.height(12.dp))
        RgCard(
            backgroundColor = RgColors.SurfaceElevated,
            onClick = { showOemBatteryGuide = true }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = RgColors.WarningAmber)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery & Reliability Guide (Xiaomi, Samsung, OnePlus)", style = MaterialTheme.typography.titleMedium)
                    Text("Tap for steps so Android does not silently stop Pacehold in the background.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onContinueToDashboard,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RgColors.AccentTeal,
                contentColor = RgColors.Background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                if (permissions.coreTrackingReady) "Open Dashboard" else "Continue (Configure Later)",
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (permissions.isLiteEdition) {
                "Pacehold Lite excludes AccessibilityService and Overlay permissions for Google Play Protect and UPI/banking app compatibility. App-level tracking, limits, alerts, PIN security, history, stats, and streaks work normally; log Shorts/Reels manually."
            } else {
                "Android 13+ note: If sideloaded, Android may show \"Restricted setting\" for Accessibility. Open App Info → ⋮ menu → Allow restricted settings before enabling. Apps installed from Google Play do not require this extra step."
            },
            style = MaterialTheme.typography.bodySmall,
            color = RgColors.TextMuted
        )
        Spacer(Modifier.height(16.dp))
    }

    // Google Play-compliant Prominent In-App Disclosure for AccessibilityService API
    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false },
            containerColor = RgColors.Surface,
            title = {
                Text("AccessibilityService API Disclosure", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Pacehold uses Android's AccessibilityService API solely to support its core digital discipline and self-blocking features:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RgColors.TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "• What it accesses: Foreground app window changes, UI element resource IDs/labels on supported short-video apps (YouTube, Instagram, Facebook, TikTok), and vertical scroll events.\n" +
                            "• Why it is used: To detect when a restricted app or Shorts/Reels player opens, estimate short-video session duration, and present your cooldown/PIN restriction screen when your chosen limit is reached.\n" +
                            "• Privacy & security: Pacehold is NOT an accessibility tool for disabilities. It permanently exempts emergency dialers and major UPI/banking/payment apps, and NEVER reads passwords, keystrokes, private messages, payment screens, or audio. It has ZERO INTERNET permission — no data is ever collected, stored off-device, or shared.\n" +
                            "• Payment apps note (India): Google Pay and some UPI apps may still pause payments while any unverified/sideloaded Accessibility Service is enabled. Turn it OFF and reboot if prompted.\n" +
                            "• User control: You can revoke this permission anytime in Android Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAcceptAccessibilityDisclosure()
                        showAccessibilityDisclosure = false
                        context.startActivity(PermissionHelper.accessibilityIntent())
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RgColors.AccentTeal,
                        contentColor = RgColors.Background
                    )
                ) {
                    Text("Accept & Open Settings", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityDisclosure = false }) {
                    Text("Not Now", color = RgColors.TextSecondary)
                }
            }
        )
    }

    if (showOemBatteryGuide) {
        OemBatteryGuideDialog(onDismiss = { showOemBatteryGuide = false })
    }
}

@Composable
fun OemBatteryGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RgColors.Surface,
        title = { Text("Keep Pacehold Reliable in Background") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Some Android manufacturers aggressively close background services. Follow the step for your phone:\n\n" +
                        "• Xiaomi / Redmi / POCO (MIUI & HyperOS):\n" +
                        "  Settings → Apps → Manage Apps → Pacehold → Battery Saver → No restrictions. Enable Autostart if shown.\n\n" +
                        "• Samsung (One UI):\n" +
                        "  Settings → Apps → Pacehold → Battery → Unrestricted. Remove from Sleeping apps.\n\n" +
                        "• OnePlus / Oppo / Realme (OxygenOS / ColorOS):\n" +
                        "  Settings → Apps → Pacehold → Battery usage → Allow background activity & disable Optimize.\n\n" +
                        "• Vivo / iQOO (Funtouch OS):\n" +
                        "  Settings → Battery → Background power consumption → Pacehold → High background power usage.\n\n" +
                        "• Android 13+ Sideloaded Builds:\n" +
                        "  If Accessibility is grayed out, open App Info → ⋮ menu → Allow restricted settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It", color = RgColors.AccentTeal, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    why: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    RgCard(
        borderColor = if (granted) RgColors.AccentTeal.copy(alpha = 0.45f) else RgColors.SurfaceBorder
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) RgColors.AccentTeal else RgColors.TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusPill(
                text = if (granted) "Granted" else "Needed",
                color = if (granted) RgColors.AccentTeal else RgColors.WarningAmber,
                backgroundColor = if (granted) RgColors.AccentTealDim else RgColors.WarningAmberDim
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(why, style = MaterialTheme.typography.bodySmall, color = RgColors.TextSecondary)
        if (!granted) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(actionLabel, color = RgColors.AccentTeal)
            }
        }
    }
}
