package com.reelguard.app.ui.screens

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reelguard.app.ReelGuardApp
import com.reelguard.app.core.model.RestrictionEventType
import com.reelguard.app.core.security.PinHasher
import com.reelguard.app.ui.components.PinKeypad
import com.reelguard.app.ui.components.RgCard
import com.reelguard.app.ui.components.SectionLabel
import com.reelguard.app.ui.theme.ReelGuardTheme
import com.reelguard.app.ui.theme.RgColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen restriction & intentional interruption Activity (Pacehold).
 * Calm Obsidian aesthetic with gentle breathing ring cooldown before PIN override.
 */
class BlockingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val ruleId = intent.getStringExtra(EXTRA_RULE_ID) ?: "limit"
        val ruleName = intent.getStringExtra(EXTRA_RULE_NAME) ?: "Daily Limit"
        val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL) ?: "This app"
        val usedMs = intent.getLongExtra(EXTRA_USED_MS, 0L)
        val limitMinutes = intent.getIntExtra(EXTRA_LIMIT_MINUTES, 30)
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Daily usage limit reached."

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHomeAndFinish()
            }
        })

        val app = application as ReelGuardApp

        setContent {
            ReelGuardTheme {
                BlockingScreenContent(
                    app = app,
                    ruleId = ruleId,
                    ruleName = ruleName,
                    pkg = pkg,
                    appLabel = appLabel,
                    usedMs = usedMs,
                    limitMinutes = limitMinutes,
                    reason = reason,
                    onGoHome = { goHomeAndFinish() },
                    onOverrideGranted = { finish() }
                )
            }
        }
    }

    private fun goHomeAndFinish() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }

    companion object {
        const val EXTRA_RULE_ID = "rule_id"
        const val EXTRA_RULE_NAME = "rule_name"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_APP_LABEL = "app_label"
        const val EXTRA_USED_MS = "used_ms"
        const val EXTRA_LIMIT_MINUTES = "limit_minutes"
        const val EXTRA_REASON = "reason"
    }
}

private enum class BlockerStep { LOCKED, COOLDOWN, PIN_ENTRY }

@Composable
private fun BlockingScreenContent(
    app: ReelGuardApp,
    ruleId: String,
    ruleName: String,
    pkg: String,
    appLabel: String,
    usedMs: Long,
    limitMinutes: Int,
    reason: String,
    onGoHome: () -> Unit,
    onOverrideGranted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val repo = app.container.repository
    val dateCalc = repo.dateCalc

    var step by remember { mutableStateOf(BlockerStep.LOCKED) }
    var cooldownLeft by remember { mutableIntStateOf(30) }
    var overrideGrantMin by remember { mutableIntStateOf(10) }
    var maxOverrides by remember { mutableIntStateOf(3) }
    var overridesUsed by remember { mutableIntStateOf(0) }
    var hasPin by remember { mutableStateOf(false) }
    var trustedMode by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val p = repo.prefs.current()
        cooldownLeft = p.overrideCooldownSeconds
        overrideGrantMin = p.overrideGrantMinutes
        maxOverrides = p.maxOverridesPerDay
        hasPin = p.hasUserPin
        trustedMode = p.trustedPinModeEnabled && p.hasTrustedPin
        overridesUsed = repo.overridesUsedToday()
    }

    LaunchedEffect(step) {
        if (step == BlockerStep.COOLDOWN) {
            while (cooldownLeft > 0) {
                delay(1_000L)
                cooldownLeft--
            }
            step = BlockerStep.PIN_ENTRY
        }
    }

    val canOverride = PinHasher.canOverrideToday(overridesUsed, maxOverrides)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(RgColors.DangerRoseDim.copy(alpha = 0.55f), RgColors.Background))
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(RgColors.DangerRoseDim)
                .border(1.5.dp, RgColors.DangerRose.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.PauseCircleOutline,
                contentDescription = null,
                tint = RgColors.DangerRose,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("PACEHOLD · ${ruleName.uppercase()}")
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Daily Limit Reached",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = reason,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = RgColors.TextSecondary
        )

        Spacer(Modifier.height(18.dp))
        RgCard(borderColor = RgColors.DangerRose.copy(alpha = 0.4f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("TIME USED TODAY")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${dateCalc.formatDurationShort(usedMs)} / ${dateCalc.formatMinutesCompact(limitMinutes)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RgColors.DangerRose
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Remaining allowed time: 0 minutes · Overrides today: $overridesUsed / $maxOverrides",
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextMuted
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        when (step) {
            BlockerStep.LOCKED -> {
                Button(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RgColors.AccentTeal,
                        contentColor = RgColors.Background
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Default.Home, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Return to Home Screen", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))
                if (canOverride && hasPin) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                repo.recordRestrictionEvent(
                                    ruleId, pkg, RestrictionEventType.BYPASS_ATTEMPT,
                                    (usedMs / 60_000L).toInt(), limitMinutes,
                                    note = "Requested override interruption for $appLabel"
                                )
                            }
                            step = if (cooldownLeft > 0) BlockerStep.COOLDOWN else BlockerStep.PIN_ENTRY
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = RgColors.TextSecondary)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (trustedMode) "Request Trusted Person Override" else "Request Emergency Override (+${overrideGrantMin}m)",
                            color = RgColors.TextSecondary
                        )
                    }
                } else if (!canOverride) {
                    Text(
                        "Maximum daily overrides ($maxOverrides) reached. Come back after your daily reset.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.DangerRose,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        "No PIN configured yet. Set a 4–6 digit PIN in Pacehold → Security to enable temporary overrides.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RgColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            BlockerStep.COOLDOWN -> {
                val infiniteTransition = rememberInfiniteTransition(label = "breath")
                val scale by infiniteTransition.animateFloat(
                    initialValue = 0.72f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "breath_scale"
                )
                RgCard(backgroundColor = RgColors.SurfaceElevated) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("HOLD YOUR PACE")
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = (size.minDimension / 2f) * scale
                                drawCircle(color = RgColors.AccentTeal.copy(alpha = 0.14f), radius = r)
                                drawCircle(color = RgColors.AccentTeal.copy(alpha = 0.65f), radius = r, style = Stroke(width = 4f))
                            }
                            Text(
                                "${cooldownLeft}s",
                                style = MaterialTheme.typography.displaySmall,
                                color = RgColors.AccentTeal
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Take one slow breath.\nIs opening $appLabel worth breaking your streak?",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Override unlocks when timer ends", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RgColors.AccentTeal, contentColor = RgColors.Background),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Nevermind — Keep My Day", fontWeight = FontWeight.Bold)
                }
            }

            BlockerStep.PIN_ENTRY -> {
                Text(
                    if (trustedMode) "Enter Trusted Person's PIN" else "Enter your Pacehold PIN",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                PinKeypad(
                    enteredLength = pinInput.length,
                    onDigit = { d -> if (pinInput.length < 6) { pinInput += d; errorMsg = null } },
                    onBackspace = { if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1) },
                    submitLabel = "Unlock for $overrideGrantMin min",
                    errorText = errorMsg,
                    onSubmit = {
                        scope.launch {
                            val (ok, usedTrusted) = app.container.pinManager.verifyForOverride(pinInput)
                            if (ok) {
                                val expiresAt = System.currentTimeMillis() + overrideGrantMin * 60_000L
                                repo.prefs.saveRuleOverride(ruleId, expiresAt)
                                repo.recordRestrictionEvent(
                                    ruleId, pkg, RestrictionEventType.OVERRIDE_GRANTED,
                                    (usedMs / 60_000L).toInt(), limitMinutes,
                                    usedTrustedPin = usedTrusted,
                                    note = "Override granted for ${overrideGrantMin}m"
                                )
                                onOverrideGranted()
                            } else {
                                pinInput = ""
                                errorMsg = if (trustedMode) "Incorrect trusted person's PIN." else "Incorrect PIN."
                                repo.recordRestrictionEvent(
                                    ruleId, pkg, RestrictionEventType.OVERRIDE_DENIED,
                                    (usedMs / 60_000L).toInt(), limitMinutes,
                                    note = "Incorrect PIN entered on restriction screen"
                                )
                            }
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onGoHome, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Cancel & Return Home", color = RgColors.TextSecondary)
                }
            }
        }
    }
}
