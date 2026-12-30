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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.core.tracking.TrackedApps
import com.reelguard.app.data.repository.DayLiveState
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.RgLinearProgress
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

@Composable
fun AppAnalyticsScreen(
    dayState: DayLiveState?,
    dateCalc: DateResetCalculator,
    onOpenShortsTracking: () -> Unit,
    onOpenStats: () -> Unit
) {
    val apps = dayState?.appUsage.orEmpty()
    val totalMs = (dayState?.totalScreenMs ?: 0L).coerceAtLeast(1L)
    val instagramMs = apps.filter { it.packageName == TrackedApps.INSTAGRAM || it.packageName == TrackedApps.INSTAGRAM_LITE }.sumOf { it.foregroundMs }
    val youtubeMs = apps.filter { it.packageName == TrackedApps.YOUTUBE }.sumOf { it.foregroundMs }
    val facebookMs = apps.filter { it.packageName == TrackedApps.FACEBOOK || it.packageName == TrackedApps.FACEBOOK_LITE }.sumOf { it.foregroundMs }
    val otherSocialMs = ((dayState?.socialTotalMs ?: 0L) - instagramMs - youtubeMs - facebookMs).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("App Usage Analytics", style = MaterialTheme.typography.headlineMedium)
        Text("Real foreground tracking from Android UsageStatsManager", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(14.dp))

        // Key social breakdown grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BreakdownCard("INSTAGRAM", dateCalc.formatDurationShort(instagramMs), RgColors.DangerRose, Modifier.weight(1f))
            BreakdownCard("YOUTUBE", dateCalc.formatDurationShort(youtubeMs), RgColors.WarningAmber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BreakdownCard("FACEBOOK", dateCalc.formatDurationShort(facebookMs), RgColors.AccentBlue, Modifier.weight(1f))
            BreakdownCard("OTHER SOCIAL", dateCalc.formatDurationShort(otherSocialMs), RgColors.PurpleSoft, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenShortsTracking, modifier = Modifier.weight(1f)) {
                Text("Shorts & Reels", color = RgColors.AccentTeal)
            }
            OutlinedButton(onClick = onOpenStats, modifier = Modifier.weight(1f)) {
                Text("Weekly / Monthly", color = RgColors.AccentTeal)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("ALL TRACKED APPS TODAY")
        Spacer(Modifier.height(8.dp))

        if (apps.isEmpty()) {
            RgCard {
                Text("No usage data recorded yet today.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Grant Usage Access and open a few apps to see live foreground usage and open counts.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                apps.forEach { app ->
                    val share = app.foregroundMs.toFloat() / totalMs.toFloat()
                    RgCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        app.appLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RgColors.TextPrimary
                                    )
                                    if (app.isSocialMedia) {
                                        Spacer(Modifier.padding(start = 6.dp))
                                        StatusPill(
                                            text = "Social",
                                            color = RgColors.WarningAmber,
                                            backgroundColor = RgColors.WarningAmberDim
                                        )
                                    }
                                }
                                Text(
                                    "${app.openCount} opens · ${(share * 100).toInt()}% of screen time",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                dateCalc.formatDurationShort(app.foregroundMs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (app.isSocialMedia) RgColors.WarningAmber else RgColors.AccentTeal
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        RgLinearProgress(
                            progress = share,
                            color = if (app.isSocialMedia) RgColors.WarningAmber else RgColors.AccentTeal,
                            height = 6.dp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun BreakdownCard(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    RgCard(modifier = modifier, borderColor = color.copy(alpha = 0.25f)) {
        SectionLabel(label)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
    }
}
