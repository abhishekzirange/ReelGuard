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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelguard.app.core.model.BlockingMode
import com.reelguard.app.core.model.LimitTargetType
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.data.db.LimitRuleEntity
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.ui.components.PinKeypad
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.theme.RgColors

@Composable
fun LimitsConfigScreen(
    rules: List<LimitRuleEntity>,
    prefs: AppPreferences,
    dateCalc: DateResetCalculator,
    onUpdateRule: (LimitRuleEntity) -> Unit,
    onSetResetTime: (Int, Int) -> Unit,
    onPauseBlocking: (Int) -> Unit,
    onResumeBlocking: () -> Unit,
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Weekday, 1 = Weekend
    var unlockedForSession by remember { mutableStateOf(false) }
    var showPinGate by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val needsLock = prefs.lockedModeEnabled && prefs.hasUserPin && !unlockedForSession

    fun guardedAction(action: () -> Unit) {
        if (needsLock) {
            pendingAction = action
            showPinGate = true
        } else {
            action()
        }
    }

    val isPaused = prefs.pauseUntilEpochMs > System.currentTimeMillis()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Daily Limits", style = MaterialTheme.typography.headlineMedium)
        Text(
            if (needsLock) "Locked mode active · PIN required to edit limits" else "Set weekday & weekend rules, thresholds, and blocking mode",
            style = MaterialTheme.typography.bodySmall,
            color = if (needsLock) RgColors.WarningAmber else RgColors.TextSecondary
        )

        Spacer(Modifier.height(12.dp))
        // Temporary Pause & Reset Time card
        RgCard(backgroundColor = RgColors.SurfaceElevated) {
            SectionLabel("TEMPORARY PAUSE")
            Spacer(Modifier.height(6.dp))
            if (isPaused) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Blocking is currently paused", color = RgColors.AccentBlue, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = onResumeBlocking,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RgColors.AccentTeal, contentColor = RgColors.Background)
                    ) {
                        Text("Resume")
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { mins ->
                        OutlinedButton(
                            onClick = { guardedAction { onPauseBlocking(mins) } },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("${mins}m", color = RgColors.AccentTeal, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionLabel("DAILY RESET TIME")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Resets at %02d:%02d".format(prefs.resetHour, prefs.resetMinute),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "12am", 3 to "3am", 4 to "4am", 5 to "5am").forEach { (h, lbl) ->
                        FilterChip(
                            selected = prefs.resetHour == h,
                            onClick = { guardedAction { onSetResetTime(h, 0) } },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = RgColors.Surface,
            contentColor = RgColors.AccentTeal
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Weekdays") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Weekends") })
        }

        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rules.forEach { rule ->
                val isWeekendTab = selectedTab == 1
                val limitVal = if (isWeekendTab) rule.weekendLimitMin else rule.weekdayLimitMin
                val maxSlider = when (rule.targetType) {
                    LimitTargetType.DEVICE_TOTAL.name -> 600f
                    LimitTargetType.SOCIAL_TOTAL.name -> 300f
                    else -> 180f
                }
                val isShortRule = rule.targetType == LimitTargetType.SHORT_VIDEO.name

                RgCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${dateCalc.formatMinutesCompact(limitVal)} · Warn ${rule.warningFirstPct}%/${rule.warningSecondPct}% · Block ${rule.blockThresholdPct}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = RgColors.AccentTeal
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { enabled ->
                                guardedAction { onUpdateRule(rule.copy(enabled = enabled)) }
                            }
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = limitVal.toFloat().coerceIn(5f, maxSlider),
                        onValueChange = { newVal ->
                            val rounded = ((newVal / 5f).toInt() * 5).coerceAtLeast(5)
                            guardedAction {
                                val updated = if (isWeekendTab) rule.copy(weekendLimitMin = rounded) else rule.copy(weekdayLimitMin = rounded)
                                onUpdateRule(updated)
                            }
                        },
                        valueRange = 5f..maxSlider,
                        colors = SliderDefaults.colors(
                            thumbColor = RgColors.AccentTeal,
                            activeTrackColor = RgColors.AccentTeal
                        )
                    )

                    // Warning & Blocking threshold selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = rule.warningFirstPct == 75 && rule.warningSecondPct == 90,
                            onClick = { guardedAction { onUpdateRule(rule.copy(warningFirstPct = 75, warningSecondPct = 90)) } },
                            label = { Text("75% / 90%") }
                        )
                        FilterChip(
                            selected = rule.warningFirstPct == 60 && rule.warningSecondPct == 85,
                            onClick = { guardedAction { onUpdateRule(rule.copy(warningFirstPct = 60, warningSecondPct = 85)) } },
                            label = { Text("60% / 85%") }
                        )
                        FilterChip(
                            selected = rule.blockThresholdPct == 100,
                            onClick = { guardedAction { onUpdateRule(rule.copy(blockThresholdPct = 100)) } },
                            label = { Text("Block 100%") }
                        )
                    }

                    if (isShortRule) {
                        Spacer(Modifier.height(8.dp))
                        SectionLabel("BLOCKING MODE")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = rule.blockingMode == BlockingMode.SHORT_VIDEO_ONLY.name,
                                onClick = { guardedAction { onUpdateRule(rule.copy(blockingMode = BlockingMode.SHORT_VIDEO_ONLY.name)) } },
                                label = { Text("Mode B: Shorts/Reels") }
                            )
                            FilterChip(
                                selected = rule.blockingMode == BlockingMode.APP_BLOCK.name,
                                onClick = { guardedAction { onUpdateRule(rule.copy(blockingMode = BlockingMode.APP_BLOCK.name)) } },
                                label = { Text("Mode A: Whole App") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Fallback to whole-app block if unreliable",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = rule.fallbackToWholeApp,
                                onCheckedChange = { fb ->
                                    guardedAction { onUpdateRule(rule.copy(fallbackToWholeApp = fb)) }
                                }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showPinGate) {
        var pin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinGate = false; pendingAction = null },
            containerColor = RgColors.Surface,
            title = { Text("Locked Mode PIN Required") },
            text = {
                PinKeypad(
                    enteredLength = pin.length,
                    onDigit = { d -> if (pin.length < 6) { pin += d; err = null } },
                    onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                    errorText = err,
                    submitLabel = "Unlock Editing",
                    onSubmit = {
                        onVerifyPin(pin) { ok ->
                            if (ok) {
                                unlockedForSession = true
                                showPinGate = false
                                pendingAction?.invoke()
                                pendingAction = null
                            } else {
                                pin = ""
                                err = "Incorrect PIN."
                            }
                        }
                    }
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPinGate = false; pendingAction = null }) {
                    Text("Cancel", color = RgColors.TextSecondary)
                }
            }
        )
    }
}
