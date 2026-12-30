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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import com.reelguard.app.core.security.PinManager
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.ui.components.PinKeypad
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.components.StatusPill
import com.reelguard.app.ui.theme.RgColors

private enum class PinModalMode { NONE, SET_USER, SET_TRUSTED, VERIFY_TO_UNLOCK_LOCKED }

@Composable
fun PinSecurityScreen(
    prefs: AppPreferences,
    onSetUserPin: (String, (PinManager.PinResult) -> Unit) -> Unit,
    onSetTrustedPin: (String, (PinManager.PinResult) -> Unit) -> Unit,
    onRemoveTrustedPin: () -> Unit,
    onSetLockedMode: (Boolean) -> Unit,
    onSetOverridePolicy: (cooldownSec: Int, grantMin: Int, maxPerDay: Int) -> Unit,
    onVerifySettingsPin: (String, (Boolean) -> Unit) -> Unit
) {
    var modalMode by remember { mutableStateOf(PinModalMode.NONE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("PIN & Security", style = MaterialTheme.typography.headlineMedium)
        Text("Android Keystore AES-256-GCM + PBKDF2-SHA256 protection", style = MaterialTheme.typography.bodySmall)

        Spacer(Modifier.height(14.dp))
        // Primary User PIN Card
        RgCard(
            borderColor = if (prefs.hasUserPin) RgColors.AccentTeal.copy(alpha = 0.4f) else RgColors.WarningAmber.copy(alpha = 0.4f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = RgColors.AccentTeal)
                    Spacer(Modifier.padding(start = 8.dp))
                    Text("Primary PIN (4–6 digits)", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    text = if (prefs.hasUserPin) "Active" else "Not Set",
                    color = if (prefs.hasUserPin) RgColors.AccentTeal else RgColors.WarningAmber,
                    backgroundColor = if (prefs.hasUserPin) RgColors.AccentTealDim else RgColors.WarningAmberDim
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Never stored in plain text. Required for overrides and (in Locked Mode) editing limits.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { modalMode = PinModalMode.SET_USER },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RgColors.AccentTeal, contentColor = RgColors.Background),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (prefs.hasUserPin) "Change Primary PIN" else "Set Primary PIN", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))
        // Trusted Person PIN (Stronger discipline mode)
        RgCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = RgColors.PurpleSoft)
                    Spacer(Modifier.padding(start = 8.dp))
                    Text("Trusted Person's PIN", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    text = if (prefs.hasTrustedPin && prefs.trustedPinModeEnabled) "Strict" else "Optional",
                    color = if (prefs.hasTrustedPin) RgColors.PurpleSoft else RgColors.TextMuted,
                    backgroundColor = RgColors.SurfaceElevated
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Ask a friend or family member to set a separate PIN. When active, overrides and locked edits require their PIN instead of yours.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { modalMode = PinModalMode.SET_TRUSTED },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                    enabled = prefs.hasUserPin
                ) {
                    Text(if (prefs.hasTrustedPin) "Update Trusted PIN" else "Configure Trusted PIN")
                }
                if (prefs.hasTrustedPin) {
                    OutlinedButton(onClick = onRemoveTrustedPin, shape = RoundedCornerShape(12.dp)) {
                        Text("Remove", color = RgColors.DangerRose)
                    }
                }
            }
            if (!prefs.hasUserPin) {
                Spacer(Modifier.height(6.dp))
                Text("Set your Primary PIN first.", style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
            }
        }

        Spacer(Modifier.height(12.dp))
        // Locked Mode Toggle
        RgCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Locked Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Require PIN before changing daily limits, pausing blocking, or disabling protection.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = prefs.lockedModeEnabled,
                    enabled = prefs.hasUserPin,
                    onCheckedChange = { enable ->
                        if (enable) {
                            onSetLockedMode(true)
                        } else {
                            modalMode = PinModalMode.VERIFY_TO_UNLOCK_LOCKED
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        // Override policy controls
        RgCard {
            SectionLabel("OVERRIDE COOLDOWN")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 30, 60, 180).forEach { sec ->
                    FilterChip(
                        selected = prefs.overrideCooldownSeconds == sec,
                        onClick = { onSetOverridePolicy(sec, prefs.overrideGrantMinutes, prefs.maxOverridesPerDay) },
                        label = { Text(if (sec >= 60) "${sec / 60}m" else "${sec}s") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("OVERRIDE DURATION")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { min ->
                    FilterChip(
                        selected = prefs.overrideGrantMinutes == min,
                        onClick = { onSetOverridePolicy(prefs.overrideCooldownSeconds, min, prefs.maxOverridesPerDay) },
                        label = { Text("${min}m") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("MAX OVERRIDES PER DAY")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2, 3, 5).forEach { count ->
                    FilterChip(
                        selected = prefs.maxOverridesPerDay == count,
                        onClick = { onSetOverridePolicy(prefs.overrideCooldownSeconds, prefs.overrideGrantMinutes, count) },
                        label = { Text("$count") }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        // Honest system limitations notice
        RgCard(borderColor = RgColors.WarningAmber.copy(alpha = 0.4f), backgroundColor = RgColors.SurfaceElevated) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RgColors.WarningAmber)
                Spacer(Modifier.padding(start = 10.dp))
                Column {
                    Text("Android System-Level Limitations", style = MaterialTheme.typography.labelLarge, color = RgColors.WarningAmber)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "No normal Android app can be made impossible to bypass. A determined user can revoke Accessibility/Usage permissions in Android Settings, force-stop the app, or uninstall it. For stricter enforcement, combine Trusted Person's PIN with accountability or OS-level parental controls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (modalMode != PinModalMode.NONE) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var confirming by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        val title = when (modalMode) {
            PinModalMode.SET_USER -> if (confirming) "Confirm Primary PIN" else "Enter New Primary PIN"
            PinModalMode.SET_TRUSTED -> if (confirming) "Confirm Trusted Person's PIN" else "Enter Trusted Person's PIN"
            PinModalMode.VERIFY_TO_UNLOCK_LOCKED -> "Enter PIN to Disable Locked Mode"
            PinModalMode.NONE -> ""
        }

        AlertDialog(
            onDismissRequest = { modalMode = PinModalMode.NONE },
            containerColor = RgColors.Surface,
            title = { Text(title) },
            text = {
                val activeStr = if (confirming) confirmPin else pin
                PinKeypad(
                    enteredLength = activeStr.length,
                    onDigit = { d ->
                        error = null
                        if (confirming) {
                            if (confirmPin.length < 6) confirmPin += d
                        } else {
                            if (pin.length < 6) pin += d
                        }
                    },
                    onBackspace = {
                        if (confirming) {
                            if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                        } else {
                            if (pin.isNotEmpty()) pin = pin.dropLast(1)
                        }
                    },
                    errorText = error,
                    submitLabel = when {
                        modalMode == PinModalMode.VERIFY_TO_UNLOCK_LOCKED -> "Disable Locked Mode"
                        confirming -> "Save PIN"
                        else -> "Next"
                    },
                    onSubmit = {
                        when (modalMode) {
                            PinModalMode.VERIFY_TO_UNLOCK_LOCKED -> {
                                onVerifySettingsPin(pin) { ok ->
                                    if (ok) {
                                        onSetLockedMode(false)
                                        modalMode = PinModalMode.NONE
                                    } else {
                                        pin = ""
                                        error = "Incorrect PIN."
                                    }
                                }
                            }
                            PinModalMode.SET_USER -> {
                                if (!confirming) {
                                    confirming = true
                                } else if (pin != confirmPin) {
                                    confirmPin = ""
                                    error = "PINs do not match."
                                } else {
                                    onSetUserPin(pin) { res ->
                                        when (res) {
                                            is PinManager.PinResult.Success -> modalMode = PinModalMode.NONE
                                            is PinManager.PinResult.Error -> {
                                                error = res.message
                                                confirming = false
                                                pin = ""
                                                confirmPin = ""
                                            }
                                        }
                                    }
                                }
                            }
                            PinModalMode.SET_TRUSTED -> {
                                if (!confirming) {
                                    confirming = true
                                } else if (pin != confirmPin) {
                                    confirmPin = ""
                                    error = "PINs do not match."
                                } else {
                                    onSetTrustedPin(pin) { res ->
                                        when (res) {
                                            is PinManager.PinResult.Success -> modalMode = PinModalMode.NONE
                                            is PinManager.PinResult.Error -> {
                                                error = res.message
                                                confirming = false
                                                pin = ""
                                                confirmPin = ""
                                            }
                                        }
                                    }
                                }
                            }
                            PinModalMode.NONE -> Unit
                        }
                    }
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { modalMode = PinModalMode.NONE }) {
                    Text("Cancel", color = RgColors.TextSecondary)
                }
            }
        )
    }
}
