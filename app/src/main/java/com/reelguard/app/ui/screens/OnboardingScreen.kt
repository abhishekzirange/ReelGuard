package com.reelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.theme.RgColors

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onSetupPinFirst: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(RgColors.Background, RgColors.Surface)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(RgColors.AccentTealDim)
                .border(2.dp, RgColors.AccentTeal.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "ReelGuard",
                tint = RgColors.AccentTeal,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "ReelGuard",
            style = MaterialTheme.typography.displaySmall,
            color = RgColors.TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Digital Discipline & Short-Video Control",
            style = MaterialTheme.typography.titleMedium,
            color = RgColors.AccentTeal
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Reclaim your attention from YouTube Shorts, Instagram Reels, and compulsive scrolling. Track habits accurately, interrupt endless loops, and lock your limits locally.",
            style = MaterialTheme.typography.bodyMedium,
            color = RgColors.TextSecondary
        )

        Spacer(Modifier.height(28.dp))
        FeatureRow(
            icon = Icons.Default.Speed,
            title = "Real On-Device Tracking",
            body = "Uses UsageStatsManager & Accessibility signals. Shorts/Reels video counts are clearly labeled as estimates."
        )
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            icon = Icons.Default.PhonelinkLock,
            title = "Smart Blocking Modes",
            body = "Block whole apps (Mode A) or interrupt only Shorts/Reels feeds (Mode B) with safe fallback."
        )
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            icon = Icons.Default.Lock,
            title = "100% Offline & PIN Protected",
            body = "No account, no cloud, no internet permission. Your PIN is encrypted using Android Keystore."
        )

        Spacer(Modifier.height(28.dp))
        RgCard(
            backgroundColor = RgColors.SurfaceElevated,
            borderColor = RgColors.SurfaceBorder
        ) {
            Text(
                text = "Honest Expectations",
                style = MaterialTheme.typography.labelLarge,
                color = RgColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Android does not expose exact Shorts/Reels play counts, and standard apps cannot be made impossible to uninstall or disable in system settings. ReelGuard creates real friction and honest awareness to help you stay disciplined.",
                style = MaterialTheme.typography.bodySmall,
                color = RgColors.TextSecondary
            )
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onGetStarted,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RgColors.AccentTeal,
                contentColor = RgColors.Background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Continue to Permission Setup", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSetupPinFirst,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Set Up 4–6 Digit PIN First", color = RgColors.TextPrimary)
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    RgCard(backgroundColor = RgColors.Surface) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RgColors.AccentTealDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = RgColors.AccentTeal, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = RgColors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = RgColors.TextSecondary)
            }
        }
    }
}
