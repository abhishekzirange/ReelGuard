package com.reelguard.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reelGuardDataStore: DataStore<Preferences> by preferencesDataStore(name = "pacehold_prefs")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val accessibilityDisclosureAccepted: Boolean = false,
    val resetHour: Int = 0,
    val resetMinute: Int = 0,
    val baselineDailyMinutes: Int = 270, // 4h 30m default baseline for time-saved comparison
    val pauseUntilEpochMs: Long = 0L,
    val overrideCooldownSeconds: Int = 30,
    val overrideGrantMinutes: Int = 10,
    val maxOverridesPerDay: Int = 3,
    val lockedModeEnabled: Boolean = false,
    val trustedPinModeEnabled: Boolean = false,
    val userPinCiphertext: String = "",
    val trustedPinCiphertext: String = "",
    val activeOverridesJson: String = "",
    val notificationsWarningsEnabled: Boolean = true,
    val notificationsLimitReachedEnabled: Boolean = true,
    val notificationsScrollReminderEnabled: Boolean = true,
    val scrollReminderIntervalMinutes: Int = 10,
    val notificationsDailySummaryEnabled: Boolean = true,
    val dailySummaryHour: Int = 21,
    val dailySummaryMinute: Int = 0,
    val strictForegroundMonitorEnabled: Boolean = false,
    val fallbackWhenDetectionWeak: Boolean = false,
    val lastSyncedDayKey: String = "",
    val estSavedMinMinutes: Int = 10,
    val estSavedMaxMinutes: Int = 15
) {
    val hasUserPin: Boolean get() = userPinCiphertext.isNotBlank()
    val hasTrustedPin: Boolean get() = trustedPinCiphertext.isNotBlank()
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ACCESSIBILITY_DISCLOSURE_ACCEPTED = booleanPreferencesKey("accessibility_disclosure_accepted")
        val RESET_HOUR = intPreferencesKey("reset_hour")
        val RESET_MINUTE = intPreferencesKey("reset_minute")
        val BASELINE_MIN = intPreferencesKey("baseline_min")
        val PAUSE_UNTIL = longPreferencesKey("pause_until")
        val OVERRIDE_COOLDOWN_SEC = intPreferencesKey("override_cooldown_sec")
        val OVERRIDE_GRANT_MIN = intPreferencesKey("override_grant_min")
        val MAX_OVERRIDES_DAY = intPreferencesKey("max_overrides_day")
        val LOCKED_MODE = booleanPreferencesKey("locked_mode")
        val TRUSTED_PIN_MODE = booleanPreferencesKey("trusted_pin_mode")
        val USER_PIN_ENC = stringPreferencesKey("user_pin_enc")
        val TRUSTED_PIN_ENC = stringPreferencesKey("trusted_pin_enc")
        val ACTIVE_OVERRIDES = stringPreferencesKey("active_overrides")
        val NOTIF_WARNINGS = booleanPreferencesKey("notif_warnings")
        val NOTIF_LIMIT = booleanPreferencesKey("notif_limit")
        val NOTIF_SCROLL = booleanPreferencesKey("notif_scroll")
        val SCROLL_INTERVAL_MIN = intPreferencesKey("scroll_interval_min")
        val NOTIF_SUMMARY = booleanPreferencesKey("notif_summary")
        val SUMMARY_HOUR = intPreferencesKey("summary_hour")
        val SUMMARY_MIN = intPreferencesKey("summary_min")
        val STRICT_FGS = booleanPreferencesKey("strict_fgs")
        val FALLBACK_WEAK_DETECT = booleanPreferencesKey("fallback_weak_detect")
        val LAST_SYNCED_DAY = stringPreferencesKey("last_synced_day")
        val EST_SAVED_MIN = intPreferencesKey("est_saved_min")
        val EST_SAVED_MAX = intPreferencesKey("est_saved_max")
    }

    val preferencesFlow: Flow<AppPreferences> = context.reelGuardDataStore.data.map { p ->
        AppPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            accessibilityDisclosureAccepted = p[Keys.ACCESSIBILITY_DISCLOSURE_ACCEPTED] ?: false,
            resetHour = p[Keys.RESET_HOUR] ?: 0,
            resetMinute = p[Keys.RESET_MINUTE] ?: 0,
            baselineDailyMinutes = p[Keys.BASELINE_MIN] ?: 270,
            pauseUntilEpochMs = p[Keys.PAUSE_UNTIL] ?: 0L,
            overrideCooldownSeconds = p[Keys.OVERRIDE_COOLDOWN_SEC] ?: 30,
            overrideGrantMinutes = p[Keys.OVERRIDE_GRANT_MIN] ?: 10,
            maxOverridesPerDay = p[Keys.MAX_OVERRIDES_DAY] ?: 3,
            lockedModeEnabled = p[Keys.LOCKED_MODE] ?: false,
            trustedPinModeEnabled = p[Keys.TRUSTED_PIN_MODE] ?: false,
            userPinCiphertext = p[Keys.USER_PIN_ENC] ?: "",
            trustedPinCiphertext = p[Keys.TRUSTED_PIN_ENC] ?: "",
            activeOverridesJson = p[Keys.ACTIVE_OVERRIDES] ?: "",
            notificationsWarningsEnabled = p[Keys.NOTIF_WARNINGS] ?: true,
            notificationsLimitReachedEnabled = p[Keys.NOTIF_LIMIT] ?: true,
            notificationsScrollReminderEnabled = p[Keys.NOTIF_SCROLL] ?: true,
            scrollReminderIntervalMinutes = p[Keys.SCROLL_INTERVAL_MIN] ?: 10,
            notificationsDailySummaryEnabled = p[Keys.NOTIF_SUMMARY] ?: true,
            dailySummaryHour = p[Keys.SUMMARY_HOUR] ?: 21,
            dailySummaryMinute = p[Keys.SUMMARY_MIN] ?: 0,
            strictForegroundMonitorEnabled = p[Keys.STRICT_FGS] ?: false,
            fallbackWhenDetectionWeak = p[Keys.FALLBACK_WEAK_DETECT] ?: false,
            lastSyncedDayKey = p[Keys.LAST_SYNCED_DAY] ?: "",
            estSavedMinMinutes = p[Keys.EST_SAVED_MIN] ?: 10,
            estSavedMaxMinutes = p[Keys.EST_SAVED_MAX] ?: 15
        )
    }

    suspend fun current(): AppPreferences = preferencesFlow.first()

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setAccessibilityDisclosureAccepted(accepted: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.ACCESSIBILITY_DISCLOSURE_ACCEPTED] = accepted }
    }

    suspend fun setEstimatedSessionRange(minMinutes: Int, maxMinutes: Int) {
        val safeMin = minMinutes.coerceIn(1, 60)
        val safeMax = maxMinutes.coerceAtLeast(safeMin).coerceAtMost(90)
        context.reelGuardDataStore.edit {
            it[Keys.EST_SAVED_MIN] = safeMin
            it[Keys.EST_SAVED_MAX] = safeMax
        }
    }

    suspend fun setResetTime(hour: Int, minute: Int) {
        context.reelGuardDataStore.edit {
            it[Keys.RESET_HOUR] = hour.coerceIn(0, 23)
            it[Keys.RESET_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setBaselineDailyMinutes(minutes: Int) {
        context.reelGuardDataStore.edit { it[Keys.BASELINE_MIN] = minutes.coerceIn(30, 960) }
    }

    suspend fun setPauseUntil(epochMs: Long) {
        context.reelGuardDataStore.edit { it[Keys.PAUSE_UNTIL] = epochMs }
    }

    suspend fun setOverridePolicy(cooldownSec: Int, grantMin: Int, maxPerDay: Int) {
        context.reelGuardDataStore.edit {
            it[Keys.OVERRIDE_COOLDOWN_SEC] = cooldownSec.coerceIn(0, 600)
            it[Keys.OVERRIDE_GRANT_MIN] = grantMin.coerceIn(1, 60)
            it[Keys.MAX_OVERRIDES_DAY] = maxPerDay.coerceIn(0, 20)
        }
    }

    suspend fun setLockedMode(enabled: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.LOCKED_MODE] = enabled }
    }

    suspend fun setTrustedPinMode(enabled: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.TRUSTED_PIN_MODE] = enabled }
    }

    suspend fun setUserPinEncrypted(ciphertext: String) {
        context.reelGuardDataStore.edit { it[Keys.USER_PIN_ENC] = ciphertext }
    }

    suspend fun setTrustedPinEncrypted(ciphertext: String) {
        context.reelGuardDataStore.edit { it[Keys.TRUSTED_PIN_ENC] = ciphertext }
    }

    suspend fun saveRuleOverride(ruleId: String, expiresAtMs: Long) {
        val currentMap = parseActiveOverrides(current().activeOverridesJson).toMutableMap()
        val now = System.currentTimeMillis()
        currentMap.entries.removeAll { it.value <= now }
        if (expiresAtMs > now) {
            currentMap[ruleId] = expiresAtMs
        }
        val encoded = currentMap.entries.joinToString(",") { "${it.key}=${it.value}" }
        context.reelGuardDataStore.edit { it[Keys.ACTIVE_OVERRIDES] = encoded }
    }

    suspend fun getActiveOverrides(nowMs: Long = System.currentTimeMillis()): Map<String, Long> {
        return parseActiveOverrides(current().activeOverridesJson).filterValues { it > nowMs }
    }

    suspend fun setNotificationSettings(
        warnings: Boolean,
        limitReached: Boolean,
        scrollReminder: Boolean,
        scrollIntervalMin: Int,
        dailySummary: Boolean,
        summaryHour: Int,
        summaryMinute: Int
    ) {
        context.reelGuardDataStore.edit {
            it[Keys.NOTIF_WARNINGS] = warnings
            it[Keys.NOTIF_LIMIT] = limitReached
            it[Keys.NOTIF_SCROLL] = scrollReminder
            it[Keys.SCROLL_INTERVAL_MIN] = scrollIntervalMin.coerceIn(3, 60)
            it[Keys.NOTIF_SUMMARY] = dailySummary
            it[Keys.SUMMARY_HOUR] = summaryHour.coerceIn(0, 23)
            it[Keys.SUMMARY_MIN] = summaryMinute.coerceIn(0, 59)
        }
    }

    suspend fun setStrictForegroundMonitor(enabled: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.STRICT_FGS] = enabled }
    }

    suspend fun setFallbackWhenDetectionWeak(enabled: Boolean) {
        context.reelGuardDataStore.edit { it[Keys.FALLBACK_WEAK_DETECT] = enabled }
    }

    suspend fun setLastSyncedDayKey(dayKey: String) {
        context.reelGuardDataStore.edit { it[Keys.LAST_SYNCED_DAY] = dayKey }
    }

    private fun parseActiveOverrides(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(",").mapNotNull { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) {
                parts[1].toLongOrNull()?.let { parts[0] to it }
            } else null
        }.toMap()
    }
}
