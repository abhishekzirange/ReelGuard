package com.reelguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelguard.app.core.model.StreakSummary
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

@Composable
fun StreakScreen(
    streak: StreakSummary,
    dateCalc: DateResetCalculator
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Discipline Streak", style = MaterialTheme.typography.headlineMedium)
        Text("Consecutive days staying within your configured daily limits", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(14.dp))
        RgCard(borderColor = RgColors.WarningAmber.copy(alpha = 0.4f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    SectionLabel("CURRENT STREAK")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${streak.currentStreak} days",
                        style = MaterialTheme.typography.displaySmall,
                        color = RgColors.WarningAmber
                    )
                    Text(
                        "Best: ${streak.longestStreak} days · Met: ${streak.daysMet}/${streak.daysTracked} tracked days",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(
                    Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = RgColors.WarningAmber,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        RgCard {
            SectionLabel("LAST 28 DAYS")
            Spacer(Modifier.height(10.dp))
            val weeks = streak.calendarDays.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                weeks.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { day ->
                            val bg = when {
                                !day.hasData -> RgColors.SurfaceElevated
                                day.limitMet -> RgColors.AccentTealDim
                                else -> RgColors.DangerRoseDim
                            }
                            val border = when {
                                !day.hasData -> RgColors.SurfaceBorder
                                day.limitMet -> RgColors.AccentTeal
                                else -> RgColors.DangerRose
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .border(1.dp, border.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.dayKey.takeLast(2),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (day.hasData) RgColors.TextPrimary else RgColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill("Within limit", RgColors.AccentTeal, RgColors.AccentTealDim)
                StatusPill("Exceeded", RgColors.DangerRose, RgColors.DangerRoseDim)
                StatusPill("No data", RgColors.TextMuted, RgColors.SurfaceElevated)
            }
        }

        Spacer(Modifier.height(12.dp))
        RgCard {
            SectionLabel("MILESTONES")
            Spacer(Modifier.height(10.dp))
            val milestones = listOf(
                3 to "3-Day Reset",
                7 to "1-Week Focus",
                14 to "2-Week Momentum",
                30 to "30-Day Mastery"
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                milestones.forEach { (days, title) ->
                    val unlocked = streak.longestStreak >= days
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (unlocked) RgColors.WarningAmber else RgColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.padding(start = 10.dp))
                            Column {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) RgColors.TextPrimary else RgColors.TextMuted)
                                Text("Reach a $days-day streak", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        StatusPill(
                            text = if (unlocked) "Unlocked" else "Locked",
                            color = if (unlocked) RgColors.AccentTeal else RgColors.TextMuted,
                            backgroundColor = if (unlocked) RgColors.AccentTealDim else RgColors.SurfaceElevated
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        RgCard(backgroundColor = RgColors.SurfaceElevated) {
            SectionLabel("TODAY'S SAVED TIME")
            Spacer(Modifier.height(4.dp))
            Text(
                "${dateCalc.formatDurationShort(streak.timeSavedVsBaselineMs)} saved vs baseline today",
                style = MaterialTheme.typography.titleMedium,
                color = RgColors.SuccessEmerald
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
