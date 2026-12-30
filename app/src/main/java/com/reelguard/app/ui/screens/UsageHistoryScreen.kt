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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.time.DateResetCalculator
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
    dateCalc: DateResetCalculator
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Events & Overrides, 1 = Daily Logs
    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Usage History", style = MaterialTheme.typography.headlineMedium)
        Text("Audit trail of blocks, overrides, bypass attempts, and daily totals", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Events (${events.size})") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Daily Summaries (${snapshots.size})") })
        }

        Spacer(Modifier.height(12.dp))
        if (tab == 0) {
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
        } else {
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
        Spacer(Modifier.height(20.dp))
    }
}
