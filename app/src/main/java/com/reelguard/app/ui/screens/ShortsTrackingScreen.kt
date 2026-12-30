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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.core.tracking.TrackedApps
import com.reelguard.app.data.db.ShortVideoSessionEntity
import com.reelguard.app.data.repository.DayLiveState
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShortsTrackingScreen(
    dayState: DayLiveState?,
    recentSessions: List<ShortVideoSessionEntity>,
    dateCalc: DateResetCalculator,
    onAddManualLog: (packageName: String, minutes: Int, videos: Int) -> Unit,
    onDeleteSession: (Long) -> Unit
) {
    var showLogDialog by remember { mutableStateOf(false) }
    val todaySessions = dayState?.shortVideoSessions.orEmpty()
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val ytShortsMs = todaySessions.filter { it.packageName == TrackedApps.YOUTUBE }.sumOf { it.durationMs }
    val igReelsMs = todaySessions.filter { it.packageName == TrackedApps.INSTAGRAM || it.packageName == TrackedApps.INSTAGRAM_LITE }.sumOf { it.durationMs }
    val ytVideos = todaySessions.filter { it.packageName == TrackedApps.YOUTUBE }.sumOf { it.estimatedVideos }
    val igVideos = todaySessions.filter { it.packageName == TrackedApps.INSTAGRAM || it.packageName == TrackedApps.INSTAGRAM_LITE }.sumOf { it.estimatedVideos }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Shorts & Reels Tracking", style = MaterialTheme.typography.headlineMedium)
                Text("Best-effort detection · All video counts are estimates", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { showLogDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RgColors.AccentTeal, contentColor = RgColors.Background)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Log")
            }
        }

        Spacer(Modifier.height(12.dp))
        // Honest limitation card
        RgCard(
            borderColor = RgColors.WarningAmber.copy(alpha = 0.45f),
            backgroundColor = RgColors.SurfaceElevated
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, contentDescription = null, tint = RgColors.WarningAmber)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (com.reelguard.app.BuildConfig.IS_LITE) {
                        "ReelGuard Lite omits Accessibility Service for Google Play Protect compatibility, so automatic Shorts/Reels sub-screen detection is unavailable. Use the Log button above to record short-video sessions manually while app-level tracking and daily alerts run automatically."
                    } else {
                        "Android provides no universal API for exact Shorts/Reels video counts. ReelGuard estimates sessions and scroll transitions using Accessibility UI signals (view IDs, screen classes, and labels). App updates can change these signals — use the Log button anytime to adjust or record manually."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("YOUTUBE SHORTS")
                Spacer(Modifier.height(6.dp))
                Text(dateCalc.formatDurationShort(ytShortsMs), style = MaterialTheme.typography.headlineMedium, color = RgColors.WarningAmber)
                Text("Est. $ytVideos videos", style = MaterialTheme.typography.bodySmall)
            }
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("INSTAGRAM REELS")
                Spacer(Modifier.height(6.dp))
                Text(dateCalc.formatDurationShort(igReelsMs), style = MaterialTheme.typography.headlineMedium, color = RgColors.DangerRose)
                Text("Est. $igVideos videos", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("TODAY'S SESSIONS (${todaySessions.size})")
        Spacer(Modifier.height(8.dp))

        val displayList = if (todaySessions.isNotEmpty()) todaySessions else recentSessions.take(15)
        if (displayList.isEmpty()) {
            RgCard {
                Text("No Shorts or Reels sessions detected yet.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Make sure Accessibility Service is enabled, or tap Log above to manually record a session.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayList.forEach { s ->
                    val badgeColor = when (s.confidenceLevel) {
                        "HIGH" -> RgColors.AccentTeal
                        "MEDIUM" -> RgColors.WarningAmber
                        "MANUAL" -> RgColors.AccentBlue
                        else -> RgColors.TextMuted
                    }
                    RgCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(s.platform, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(
                                        text = if (s.isManualEntry) "MANUAL" else s.confidenceLevel,
                                        color = badgeColor,
                                        backgroundColor = badgeColor.copy(alpha = 0.14f)
                                    )
                                }
                                Text(
                                    "${s.dayKey} · ${timeFmt.format(Date(s.startedAtMs))} · est. ${s.estimatedVideos} videos",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Signal: ${s.detectionSource}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RgColors.TextMuted
                                )
                            }
                            Text(
                                dateCalc.formatDurationShort(s.durationMs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RgColors.TextPrimary
                            )
                            IconButton(onClick = { onDeleteSession(s.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RgColors.TextMuted)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }

    if (showLogDialog) {
        var selectedPkg by remember { mutableStateOf(TrackedApps.YOUTUBE) }
        var minutesStr by remember { mutableStateOf("10") }
        var videosStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            containerColor = RgColors.Surface,
            title = { Text("Manual Short-Video Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedPkg == TrackedApps.YOUTUBE,
                            onClick = { selectedPkg = TrackedApps.YOUTUBE },
                            label = { Text("YT Shorts") }
                        )
                        FilterChip(
                            selected = selectedPkg == TrackedApps.INSTAGRAM,
                            onClick = { selectedPkg = TrackedApps.INSTAGRAM },
                            label = { Text("IG Reels") }
                        )
                    }
                    OutlinedTextField(
                        value = minutesStr,
                        onValueChange = { minutesStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes watched") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = videosStr,
                        onValueChange = { videosStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Est. videos (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val mins = minutesStr.toIntOrNull()?.coerceIn(1, 360) ?: 5
                        val vids = videosStr.toIntOrNull() ?: 0
                        onAddManualLog(selectedPkg, mins, vids)
                        showLogDialog = false
                    }
                ) {
                    Text("Save Entry", color = RgColors.AccentTeal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text("Cancel", color = RgColors.TextSecondary)
                }
            }
        )
    }
}
