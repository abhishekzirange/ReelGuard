package com.reelguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.core.tracking.ImpulseSummaryCalculator
import com.reelguard.app.data.db.DailySnapshotEntity
import com.reelguard.app.data.db.RestrictionEventEntity
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UsageHistoryScreen(
    events: List<RestrictionEventEntity>,
    snapshots: List<DailySnapshotEntity>,
    dateCalc: DateResetCalculator,
    estSavedMinMinutes: Int = 10,
    estSavedMaxMinutes: Int = 15,
    onChangeEstRange: (minMinutes: Int, maxMinutes: Int) -> Unit = { _, _ -> }
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Summary, 1 = Daily Logs, 2 = Raw Events
    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }
    val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val summaryCalc = remember { ImpulseSummaryCalculator(clusterWindowMs = 10 * 60_000L) }

    val summary = remember(events, estSavedMinMinutes, estSavedMaxMinutes) {
        val inputs = events.map {
            ImpulseSummaryCalculator.EventInput(
                dayKey = it.dayKey,
                timestampMs = it.timestampMs,
                ruleId = it.ruleId,
                packageName = it.packageName,
                eventType = it.eventType,
                durationUsedMin = it.durationUsedMin,
                limitMin = it.limitMin,
                usedTrustedPin = it.usedTrustedPin
            )
        }
        summaryCalc.summarize(inputs, estSavedMinMinutes, estSavedMaxMinutes)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Usage History", style = MaterialTheme.typography.headlineMedium)
        Text("Grouped impulse summaries, daily totals, and full audit log", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == 0,
                onClick = { tab = 0 },
                label = { Text("Summary") }
            )
            FilterChip(
                selected = tab == 1,
                onClick = { tab = 1 },
                label = { Text("Daily (${snapshots.size})") }
            )
            FilterChip(
                selected = tab == 2,
                onClick = { tab = 2 },
                label = { Text("Raw (${events.size})") }
            )
        }

        Spacer(Modifier.height(12.dp))
        when (tab) {
            0 -> {
                // Hero Estimated Time Saved Card
                RgCard(
                    borderColor = RgColors.AccentTeal.copy(alpha = 0.4f),
                    backgroundColor = RgColors.SurfaceElevated
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel("EST. TIME SAVED FROM BLOCKS")
                        StatusPill(
                            text = "ESTIMATE",
                            color = RgColors.AccentTeal,
                            backgroundColor = RgColors.AccentTealDim
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = summaryCalc.formatMinuteRange(
                            summary.estSavedMinMinutes,
                            summary.estSavedMaxMinutes
                        ),
                        style = MaterialTheme.typography.displaySmall,
                        color = RgColors.AccentTeal
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (summary.totalResistedImpulses > 0) {
                            "Based on ${summary.totalResistedImpulses} resisted ${if (summary.totalResistedImpulses == 1) "impulse" else "impulses"} × ${estSavedMinMinutes}–${estSavedMaxMinutes}m avg session (${summary.totalBlockedAttempts} blocked ${if (summary.totalBlockedAttempts == 1) "try" else "tries"})."
                        } else {
                            "When Pacehold blocks distracting apps after your limit, we group rapid retries and estimate the time you saved."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextSecondary
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            SectionLabel("RESISTED")
                            Text("${summary.totalResistedImpulses}", style = MaterialTheme.typography.titleMedium, color = RgColors.TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SectionLabel("TOTAL BLOCKS")
                            Text("${summary.totalBlockedAttempts}", style = MaterialTheme.typography.titleMedium, color = RgColors.DangerRose)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SectionLabel("WARNINGS")
                            Text("${summary.totalWarnings}", style = MaterialTheme.typography.titleMedium, color = RgColors.WarningAmber)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            SectionLabel("OVERRIDES")
                            Text("${summary.totalOverridesGranted}", style = MaterialTheme.typography.titleMedium, color = RgColors.TextSecondary)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    SectionLabel("AVG SESSION ASSUMPTION")
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5 to 10, 10 to 15, 15 to 20).forEach { (lo, hi) ->
                            FilterChip(
                                selected = estSavedMinMinutes == lo && estSavedMaxMinutes == hi,
                                onClick = { onChangeEstRange(lo, hi) },
                                label = { Text("${lo}–${hi}m") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                RgCard(backgroundColor = RgColors.Surface) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = RgColors.TextMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Honest calculation: repeated taps on the same blocked app within 10 minutes count as 1 resisted impulse (not separate 10–15m sessions). Episodes where an override was granted are excluded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RgColors.TextMuted
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("GROUPED BY DAY & APP (${summary.appDaySummaries.size})")
                Spacer(Modifier.height(8.dp))

                if (summary.appDaySummaries.isEmpty()) {
                    RgCard {
                        Text("No grouped events yet.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Warnings, blocks, and overrides will be summarized cleanly here instead of showing a long repetitive list.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        summary.appDaySummaries.forEach { item ->
                            val hasBlocks = item.totalBlockedAttempts > 0
                            val accent = when {
                                item.resistedImpulses > 0 -> RgColors.AccentTeal
                                hasBlocks -> RgColors.DangerRose
                                else -> RgColors.WarningAmber
                            }
                            RgCard(borderColor = accent.copy(alpha = 0.28f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.appLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RgColors.TextPrimary
                                        )
                                        Text(
                                            "${item.dayKey} · ${clockFmt.format(Date(item.firstTimestampMs))}–${clockFmt.format(Date(item.lastTimestampMs))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RgColors.TextMuted
                                        )
                                    }
                                    if (item.resistedImpulses > 0) {
                                        StatusPill(
                                            text = "Est. ${summaryCalc.formatMinuteRange(item.estSavedMinMinutes, item.estSavedMaxMinutes)} saved",
                                            color = RgColors.AccentTeal,
                                            backgroundColor = RgColors.AccentTealDim
                                        )
                                    } else if (item.warningCount > 0 || item.limitReachedCount > 0) {
                                        StatusPill(
                                            text = "Alert",
                                            color = RgColors.WarningAmber,
                                            backgroundColor = RgColors.WarningAmberDim
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        SectionLabel("BLOCKED")
                                        Text(
                                            "${item.totalBlockedAttempts} ${if (item.totalBlockedAttempts == 1) "try" else "tries"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (hasBlocks) RgColors.DangerRose else RgColors.TextMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        SectionLabel("IMPULSES")
                                        Text(
                                            "${item.resistedImpulses} resisted",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (item.resistedImpulses > 0) RgColors.AccentTeal else RgColors.TextMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        SectionLabel("USED / LIMIT")
                                        Text(
                                            if (item.limitMin > 0) "${item.maxUsedMin}m / ${item.limitMin}m" else "${item.maxUsedMin}m",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RgColors.TextPrimary
                                        )
                                    }
                                }
                                if (item.warningCount > 0 || item.overrideGrantedCount > 0 || item.overrideDeniedCount > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    val extras = buildList {
                                        if (item.warningCount > 0) add("${item.warningCount} warning${if (item.warningCount > 1) "s" else ""}")
                                        if (item.overrideGrantedCount > 0) add("${item.overrideGrantedCount} override${if (item.overrideGrantedCount > 1) "s" else ""} granted")
                                        if (item.overrideDeniedCount > 0) add("${item.overrideDeniedCount} wrong PIN")
                                    }.joinToString(" · ")
                                    Text(extras, style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (snapshots.isEmpty()) {
                    RgCard {
                        Text("No daily summaries stored yet.", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snapshots.forEach { s ->
                            RgCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(s.dayKey, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(
                                        text = if (s.limitMet) "MET GOAL" else "EXCEEDED",
                                        color = if (s.limitMet) RgColors.AccentTeal else RgColors.DangerRose,
                                        backgroundColor = if (s.limitMet) RgColors.AccentTealDim else RgColors.DangerRoseDim
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        SectionLabel("SCREEN")
                                        Text(dateCalc.formatDurationShort(s.totalScreenMs), style = MaterialTheme.typography.bodyMedium, color = RgColors.TextPrimary)
                                    }
                                    Column {
                                        SectionLabel("SHORTS/REELS")
                                        Text(dateCalc.formatDurationShort(s.shortsReelsMs), style = MaterialTheme.typography.bodyMedium, color = RgColors.WarningAmber)
                                    }
                                    Column {
                                        SectionLabel("EST. VIDEOS")
                                        Text("${s.estimatedVideos}", style = MaterialTheme.typography.bodyMedium, color = RgColors.TextPrimary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        SectionLabel("BLOCKS")
                                        Text("${s.blocksTriggered}", style = MaterialTheme.typography.bodyMedium, color = RgColors.DangerRose)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (events.isEmpty()) {
                    RgCard {
                        Text("No restriction or override events yet.", style = MaterialTheme.typography.titleMedium)
                        Text("Warnings, blocks, PIN overrides, and bypass attempts will appear here automatically.", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        events.forEach { ev ->
                            val color = when {
                                ev.eventType.contains("OVERRIDE_GRANTED") -> RgColors.WarningAmber
                                ev.eventType.contains("BLOCK") || ev.eventType.contains("DENIED") || ev.eventType.contains("BYPASS") -> RgColors.DangerRose
                                ev.eventType.contains("PAUSE") -> RgColors.AccentBlue
                                else -> RgColors.AccentTeal
                            }
                            RgCard(borderColor = color.copy(alpha = 0.28f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = ev.eventType.replace('_', ' '),
                                        color = color,
                                        backgroundColor = color.copy(alpha = 0.14f)
                                    )
                                    Text(fmt.format(Date(ev.timestampMs)), style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(ev.note.ifBlank { ev.ruleId }, style = MaterialTheme.typography.bodyMedium, color = RgColors.TextPrimary)
                                Text(
                                    buildString {
                                        append("Used ${ev.durationUsedMin}m / ${ev.limitMin}m")
                                        if (ev.usedTrustedPin) append(" · Trusted PIN used")
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
