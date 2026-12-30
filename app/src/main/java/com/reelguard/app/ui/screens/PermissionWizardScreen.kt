package com.reelguard.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.reelguard.app.core.model.PermissionSnapshot
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.RgLinearProgress
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

@Composable
fun PermissionWizardScreen(
    permissions: PermissionSnapshot,
    onRefresh: () -> Unit,
    onContinueToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
            "ReelGuard explains every sensitive permission before you grant it. All data stays strictly offline on your device.",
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
            why = "Reads real foreground app time and app opening counts via UsageStatsManager. Without it, ReelGuard cannot compute screen time totals.",
            granted = permissions.hasUsageStats,
            actionLabel = "Grant Usage Access",
            onAction = { context.startActivity(PermissionHelper.usageAccessIntent()) }
        )

        if (!permissions.isLiteEdition) {
            Spacer(Modifier.height(12.dp))
            PermissionItemCard(
                icon = Icons.Default.AccessibilityNew,
                title = "Accessibility Service (Required for Blocking & Reels)",
                why = "Detects foreground app switches and best-effort UI signals for YouTube Shorts / Instagram Reels so ReelGuard can estimate sessions and enforce limits.",
                granted = permissions.hasAccessibility,
                actionLabel = "Enable Accessibility",
                onAction = { context.startActivity(PermissionHelper.accessibilityIntent()) }
            )
        }

        Spacer(Modifier.height(12.dp))
        PermissionItemCard(
            icon = Icons.Default.NotificationsActive,
            title = "Notifications (Recommended)",
            why = "Sends 75%/90% threshold warnings, continuous scrolling nudges, and your evening discipline summary.",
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
                .height(50.dp)
        ) {
            Text(
                if (permissions.coreTrackingReady) "Open Dashboard" else "Continue (Configure Later)",
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (permissions.isLiteEdition) {
                "ReelGuard Lite excludes Accessibility Service and Overlay permissions for Google Play Protect compatibility. App-level tracking, limits, alerts, PIN security, history, stats, and streaks work normally; log Shorts/Reels manually."
            } else {
                "Tip: On Android 13+, sideloaded APKs may show \"Restricted setting\" for Accessibility. Open App Info → ⋮ menu → Allow restricted settings to enable it."
            },
            style = MaterialTheme.typography.bodySmall,
            color = RgColors.TextMuted
        )
    }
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(actionLabel, color = RgColors.AccentTeal)
            }
        }
    }
}
