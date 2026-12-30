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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.data.db.DailySnapshotEntity
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.SimpleBarChart
import com.reelguard.app.ui.theme.RgColors

@Composable
fun StatisticsScreen(
    snapshots: List<DailySnapshotEntity>,
    prefs: AppPreferences,
    dateCalc: DateResetCalculator
) {
    var rangeDays by remember { mutableIntStateOf(7) } // 7 or 30
    val now = System.currentTimeMillis()
    val keys = remember(rangeDays, prefs.resetHour, prefs.resetMinute) {
        dateCalc.recentDayKeys(now, prefs.resetHour, prefs.resetMinute, rangeDays)
    }
    val map = remember(snapshots) { snapshots.associateBy { it.dayKey } }

    val screenMinutes = keys.map { (map[it]?.totalScreenMs ?: 0L) / 60_000f }
    val shortsMinutes = keys.map { (map[it]?.shortsReelsMs ?: 0L) / 60_000f }
    val shortLabels = keys.map { it.takeLast(2) } // day of month

    val activeDayIndices = keys.indices.filter { (map[keys[it]]?.totalScreenMs ?: 0L) > 0L }
    val avgScreenMin = if (activeDayIndices.isNotEmpty()) activeDayIndices.map { screenMinutes[it] }.average().toInt() else 0
    val avgShortsMin = if (activeDayIndices.isNotEmpty()) activeDayIndices.map { shortsMinutes[it] }.average().toInt() else 0
    val totalSavedMin = keys.sumOf { key ->
        val rec = map[key] ?: return@sumOf 0L
        val base = if (rec.baselineMs > 0L) rec.baselineMs else prefs.baselineDailyMinutes * 60_000L
        ((base - rec.totalScreenMs).coerceAtLeast(0L)) / 60_000L
    }.toInt()
    val totalEstVideos = keys.sumOf { map[it]?.estimatedVideos ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Statistics", style = MaterialTheme.typography.headlineMedium)
        Text("Local weekly & monthly trends compared to your baseline", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = rangeDays == 7, onClick = { rangeDays = 7 }, label = { Text("Weekly (7d)") })
            FilterChip(selected = rangeDays == 30, onClick = { rangeDays = 30 }, label = { Text("Monthly (30d)") })
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("AVG SCREEN / DAY")
                Spacer(Modifier.height(6.dp))
                Text(dateCalc.formatMinutesCompact(avgScreenMin), style = MaterialTheme.typography.headlineMedium, color = RgColors.AccentTeal)
            }
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("TIME SAVED")
                Spacer(Modifier.height(6.dp))
                Text(dateCalc.formatMinutesCompact(totalSavedMin), style = MaterialTheme.typography.headlineMedium, color = RgColors.SuccessEmerald)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("AVG SHORTS / DAY")
                Spacer(Modifier.height(6.dp))
                Text(dateCalc.formatMinutesCompact(avgShortsMin), style = MaterialTheme.typography.headlineMedium, color = RgColors.WarningAmber)
            }
            RgCard(modifier = Modifier.weight(1f)) {
                SectionLabel("EST. VIDEOS")
                Spacer(Modifier.height(6.dp))
                Text("$totalEstVideos", style = MaterialTheme.typography.headlineMedium, color = RgColors.DangerRose)
            }
        }

        Spacer(Modifier.height(14.dp))
        RgCard {
            SectionLabel("TOTAL SCREEN TIME (MINUTES)")
            Text("Amber line marks your ${dateCalc.formatMinutesCompact(prefs.baselineDailyMinutes)} baseline", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            SimpleBarChart(
                labels = shortLabels,
                values = screenMinutes,
                barColor = RgColors.AccentTeal,
                goalLineValue = prefs.baselineDailyMinutes.toFloat()
            )
        }

        Spacer(Modifier.height(12.dp))
        RgCard {
            SectionLabel("SHORTS & REELS TIME (MINUTES)")
            Text("Estimated from detected short-video sessions", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            SimpleBarChart(
                labels = shortLabels,
                values = shortsMinutes,
                barColor = RgColors.WarningAmber,
                goalLineValue = 35f
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
