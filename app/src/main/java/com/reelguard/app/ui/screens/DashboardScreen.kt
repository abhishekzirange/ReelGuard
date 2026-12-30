package com.reelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelguard.app.core.model.LimitStatus
import com.reelguard.app.core.model.PermissionSnapshot
import com.reelguard.app.core.model.RuleIds
import com.reelguard.app.core.model.StreakSummary
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.data.repository.DayLiveState
import com.reelguard.app.ui.components.PermissionBanner
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.RgLinearProgress
import com.reelguard.app.ui.components.ScreenTimeGauge
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.components.statusColor
import com.reelguard.app.ui.theme.RgColors

@Composable
fun DashboardScreen(
    dayState: DayLiveState?,
    permissions: PermissionSnapshot,
    streak: StreakSummary,
    dateCalc: DateResetCalculator,
    onRefresh: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenShortsTracking: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLimits: () -> Unit,
    onResumeBlocking: () -> Unit
) {
    val totalRule = dayState?.evaluations?.firstOrNull { it.ruleId == RuleIds.DEVICE_TOTAL }
    val ytShortsRule = dayState?.evaluations?.firstOrNull { it.ruleId == RuleIds.YOUTUBE_SHORTS }
    val igReelsRule = dayState?.evaluations?.firstOrNull { it.ruleId == RuleIds.INSTAGRAM_REELS }

    val shortLimitMin = ((ytShortsRule?.limitMinutes ?: 20) + (igReelsRule?.limitMinutes ?: 15))
    val totalScreenMs = dayState?.totalScreenMs ?: 0L
    val totalLimitMin = totalRule?.limitMinutes ?: 240
    val totalPct = totalRule?.percentUsed ?: 0f
    val remainingMs = totalRule?.remainingMs ?: (totalLimitMin * 60_000L)
    val shortMs = dayState?.totalShortsReelsMs ?: 0L
    val anyBlocked = dayState?.evaluations?.any { it.isBlocked } == true
    val isPaused = dayState?.isPaused == true

    val disciplineStatusText = when {
        isPaused -> "Blocking paused temporarily"
        anyBlocked -> "Limit exceeded – Blocking active"
        totalPct >= 90f -> "Near daily limit – Stay mindful"
        totalPct >= 75f -> "75% warning threshold reached"
        else -> "Disciplined – Within limits"
    }
    val disciplineColor = when {
        isPaused -> RgColors.AccentBlue
        anyBlocked -> RgColors.DangerRose
        totalPct >= 75f -> RgColors.WarningAmber
        else -> RgColors.AccentTeal
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(if (permissions.isLiteEdition) "Pacehold Lite" else "Pacehold", style = MaterialTheme.typography.headlineMedium)
                Text(
                    buildString {
                        append("Hold your pace · ")
                        append(if (dayState?.isWeekend == true) "Weekend" else "Weekday")
                        if (permissions.isLiteEdition) append(" · Lite")
                        append(" · Offline")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh usage", tint = RgColors.AccentTeal)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (!permissions.coreTrackingReady) {
            val missing = buildList {
                if (!permissions.hasUsageStats) add("Usage Access")
                if (!permissions.isLiteEdition && !permissions.hasAccessibility) add("Accessibility Service")
            }.joinToString(" & ")
            PermissionBanner(
                missingText = "$missing required for live tracking & alerts.",
                onFixClick = onOpenPermissions
            )
            Spacer(Modifier.height(12.dp))
        }

        if (isPaused) {
            RgCard(
                borderColor = RgColors.AccentBlue.copy(alpha = 0.5f),
                backgroundColor = RgColors.SurfaceElevated,
                onClick = onResumeBlocking
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Blocking is temporarily paused", style = MaterialTheme.typography.labelLarge, color = RgColors.AccentBlue)
                    Text("Resume Now", style = MaterialTheme.typography.labelLarge, color = RgColors.AccentTeal)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Hero Screen Time Card
        RgCard(
            borderColor = disciplineColor.copy(alpha = 0.35f),
            backgroundColor = RgColors.Surface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("TOTAL SCREEN TIME")
                StatusPill(
                    text = if (anyBlocked) "BLOCKING" else if (isPaused) "PAUSED" else "ACTIVE",
                    color = disciplineColor,
                    backgroundColor = disciplineColor.copy(alpha = 0.14f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScreenTimeGauge(
                    percentUsed = totalPct,
                    centerTitle = dateCalc.formatDurationShort(totalScreenMs),
                    centerSubtitle = "of ${dateCalc.formatMinutesCompact(totalLimitMin)}",
                    color = disciplineColor,
                    size = 138.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        SectionLabel("REMAINING ALLOWED TIME")
                        Text(
                            text = if (remainingMs == 0L) "0 minutes" else dateCalc.formatDurationShort(remainingMs),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (remainingMs == 0L) RgColors.DangerRose else RgColors.TextPrimary
                        )
                    }
                    Column {
                        SectionLabel("DISCIPLINE STATUS")
                        Text(
                            text = disciplineStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = disciplineColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Short Videos + Estimated Count Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RgCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenShortsTracking
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.PlayCircleOutline,
                        contentDescription = null,
                        tint = RgColors.DangerRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    SectionLabel("SHORT VIDEOS")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = dateCalc.formatDurationShort(shortMs),
                    style = MaterialTheme.typography.headlineMedium,
                    color = RgColors.TextPrimary
                )
                Text(
                    text = "/ ${dateCalc.formatMinutesCompact(shortLimitMin)} combined limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextMuted
                )
                Spacer(Modifier.height(8.dp))
                RgLinearProgress(
                    progress = (shortMs.toFloat() / (shortLimitMin * 60_000f).coerceAtLeast(1f)),
                    color = if (shortMs >= shortLimitMin * 60_000L) RgColors.DangerRose else RgColors.WarningAmber,
                    height = 6.dp
                )
            }

            RgCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenShortsTracking
            ) {
                SectionLabel("EST. SHORT VIDEOS")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${dayState?.estimatedVideos ?: 0}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RgColors.TextPrimary
                )
                Text(
                    text = "Estimated via UI signals",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextMuted
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tap to inspect / log →",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.AccentTeal
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Streak, Time Saved, Restrictions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricMiniCard(
                modifier = Modifier.weight(1f),
                label = "STREAK",
                value = "${streak.currentStreak}d",
                icon = Icons.Default.LocalFireDepartment,
                tint = RgColors.WarningAmber,
                onClick = onOpenStreak
            )
            MetricMiniCard(
                modifier = Modifier.weight(1f),
                label = "SAVED",
                value = dateCalc.formatDurationShort(dayState?.timeSavedVsBaselineMs ?: 0L),
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                tint = RgColors.SuccessEmerald,
                onClick = onOpenStats
            )
            MetricMiniCard(
                modifier = Modifier.weight(1f),
                label = "TRIGGERS",
                value = "${dayState?.blocksTriggeredToday ?: 0}",
                icon = Icons.Default.Shield,
                tint = RgColors.DangerRose,
                onClick = onOpenLimits
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("DAILY USAGE LIMITS")
            Text(
                "Configure",
                style = MaterialTheme.typography.labelLarge,
                color = RgColors.AccentTeal,
                modifier = Modifier.clickable(onClick = onOpenLimits)
            )
        }
        Spacer(Modifier.height(8.dp))

        RgCard {
            val evals = dayState?.evaluations.orEmpty()
            if (evals.isEmpty()) {
                Text(
                    "Grant Usage Access and refresh to view real daily progress bars.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    evals.forEach { eval ->
                        val color = statusColor(eval.status)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    eval.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (eval.isEnabled) RgColors.TextPrimary else RgColors.TextMuted
                                )
                                Text(
                                    "${dateCalc.formatDurationShort(eval.usedMs)} / ${dateCalc.formatMinutesCompact(eval.limitMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = color
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            RgLinearProgress(
                                progress = if (eval.isEnabled) eval.percentUsed / 100f else 0f,
                                color = if (eval.isEnabled) color else RgColors.SurfaceBorder,
                                height = 7.dp
                            )
                            if (eval.status == LimitStatus.LIMIT_REACHED) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Limit exceeded – Blocking active",
                                    fontSize = 11.sp,
                                    color = RgColors.DangerRose
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Quick summary footer
        RgCard(backgroundColor = RgColors.SurfaceElevated) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    SectionLabel("APP OPENS")
                    Text("${dayState?.totalAppOpens ?: 0}", style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SectionLabel("OVERRIDES")
                    Text("${dayState?.overridesUsedToday ?: 0}", style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    SectionLabel("BYPASS ATTEMPTS")
                    Text("${dayState?.bypassAttemptsToday ?: 0}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun MetricMiniCard(
    modifier: Modifier,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    RgCard(modifier = modifier, onClick = onClick) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = RgColors.TextPrimary)
        SectionLabel(label)
    }
}
