package com.reelguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reelguard.app.ReelGuardApp
import com.reelguard.app.core.model.BlockingMode
import com.reelguard.app.core.model.PermissionSnapshot
import com.reelguard.app.core.model.RestrictionEventType
import com.reelguard.app.core.model.StreakSummary
import com.reelguard.app.core.security.PinManager
import com.reelguard.app.data.db.DailySnapshotEntity
import com.reelguard.app.data.db.LimitRuleEntity
import com.reelguard.app.data.db.MonitoredAppEntity
import com.reelguard.app.data.db.RestrictionEventEntity
import com.reelguard.app.data.db.ShortVideoSessionEntity
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.data.repository.DayLiveState
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.service.DailyReportWorker
import com.reelguard.app.service.MonitorForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ReelGuardApp
    val container = app.container
    val repo = container.repository
    val pinManager = container.pinManager
    val dateCalc = repo.dateCalc

    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(app))
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _dayState = MutableStateFlow<DayLiveState?>(null)
    val dayState: StateFlow<DayLiveState?> = _dayState.asStateFlow()

    private val _installedApps = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val installedApps: StateFlow<List<Pair<String, String>>> = _installedApps.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val prefs: StateFlow<AppPreferences> = repo.prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    val rules: StateFlow<List<LimitRuleEntity>> = repo.observeRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monitoredApps: StateFlow<List<MonitoredAppEntity>> = repo.observeMonitoredApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentEvents: StateFlow<List<RestrictionEventEntity>> = repo.observeRecentEvents(200)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentShortSessions: StateFlow<List<ShortVideoSessionEntity>> = repo.observeRecentShortSessions(200)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val snapshots: StateFlow<List<DailySnapshotEntity>> = repo.observeSnapshots(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val streakSummary: StateFlow<StreakSummary> = repo.observeStreakSummary(28)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            StreakSummary(0, 0, 0, 0, 0L, emptyList())
        )

    init {
        refreshAll()
    }

    fun refreshAll() {
        _permissions.value = PermissionHelper.snapshot(app)
        viewModelScope.launch {
            _dayState.value = repo.syncTodayUsage()
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = repo.usageStats.listInstalledLaunchableApps()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.prefs.setOnboardingCompleted(true)
            refreshAll()
        }
    }

    fun setAccessibilityDisclosureAccepted(accepted: Boolean) {
        viewModelScope.launch {
            repo.prefs.setAccessibilityDisclosureAccepted(accepted)
        }
    }

    fun setEstimatedSessionRange(minMinutes: Int, maxMinutes: Int) {
        viewModelScope.launch {
            repo.prefs.setEstimatedSessionRange(minMinutes, maxMinutes)
        }
    }

    fun updateRule(rule: LimitRuleEntity) {
        viewModelScope.launch {
            repo.updateRule(rule)
            _dayState.value = repo.computeDayState()
            postMessage("Saved ${rule.displayName}")
        }
    }

    fun updateRuleBlockingMode(rule: LimitRuleEntity, mode: BlockingMode, fallbackToWhole: Boolean) {
        updateRule(rule.copy(blockingMode = mode.name, fallbackToWholeApp = fallbackToWhole))
    }

    fun setResetTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repo.prefs.setResetTime(hour, minute)
            refreshAll()
            postMessage("Daily reset time set to %02d:%02d".format(hour, minute))
        }
    }

    fun setBaselineMinutes(minutes: Int) {
        viewModelScope.launch {
            repo.prefs.setBaselineDailyMinutes(minutes)
            refreshAll()
        }
    }

    fun pauseBlockingForMinutes(minutes: Int) {
        viewModelScope.launch {
            val until = System.currentTimeMillis() + minutes * 60_000L
            repo.prefs.setPauseUntil(until)
            repo.recordRestrictionEvent(
                ruleId = "global_pause",
                packageName = "all",
                eventType = RestrictionEventType.PAUSE_STARTED,
                durationUsedMin = 0,
                limitMin = minutes,
                note = "Blocking paused for ${minutes}m"
            )
            refreshAll()
            postMessage("Blocking paused for $minutes minutes")
        }
    }

    fun resumeBlockingNow() {
        viewModelScope.launch {
            repo.prefs.setPauseUntil(0L)
            refreshAll()
            postMessage("Blocking resumed")
        }
    }

    fun addManualShortVideoLog(packageName: String, minutes: Int, estimatedVideos: Int) {
        viewModelScope.launch {
            repo.addManualShortVideoEntry(packageName, minutes, estimatedVideos)
            refreshAll()
            postMessage("Manual short-video session logged")
        }
    }

    fun deleteShortVideoSession(id: Long) {
        viewModelScope.launch {
            repo.deleteShortVideoSession(id)
            refreshAll()
        }
    }

    fun toggleMonitoredApp(packageName: String, label: String, enabled: Boolean, isCustom: Boolean = false) {
        viewModelScope.launch {
            repo.setMonitoredAppEnabled(packageName, label, enabled, isCustom)
            refreshAll()
        }
    }

    fun removeCustomMonitoredApp(packageName: String) {
        viewModelScope.launch {
            repo.removeCustomMonitoredApp(packageName)
            refreshAll()
        }
    }

    fun setUserPin(pin: String, onDone: (PinManager.PinResult) -> Unit) {
        viewModelScope.launch {
            val res = pinManager.setUserPin(pin)
            if (res is PinManager.PinResult.Success) postMessage("PIN saved securely with Android Keystore")
            onDone(res)
        }
    }

    fun setTrustedPin(pin: String, onDone: (PinManager.PinResult) -> Unit) {
        viewModelScope.launch {
            val res = pinManager.setTrustedPin(pin)
            if (res is PinManager.PinResult.Success) postMessage("Trusted person's PIN enabled")
            onDone(res)
        }
    }

    fun removeTrustedPin() {
        viewModelScope.launch {
            pinManager.removeTrustedPin()
            postMessage("Trusted person's PIN removed")
        }
    }

    fun setLockedMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setLockedMode(enabled)
            postMessage(if (enabled) "Locked mode enabled" else "Locked mode disabled")
        }
    }

    fun setOverridePolicy(cooldownSec: Int, grantMin: Int, maxPerDay: Int) {
        viewModelScope.launch {
            repo.prefs.setOverridePolicy(cooldownSec, grantMin, maxPerDay)
            postMessage("Override policy updated")
        }
    }

    fun setNotificationSettings(
        warnings: Boolean,
        limitReached: Boolean,
        scrollReminder: Boolean,
        scrollIntervalMin: Int,
        dailySummary: Boolean,
        summaryHour: Int,
        summaryMinute: Int
    ) {
        viewModelScope.launch {
            repo.prefs.setNotificationSettings(
                warnings, limitReached, scrollReminder, scrollIntervalMin,
                dailySummary, summaryHour, summaryMinute
            )
            DailyReportWorker.schedule(app, summaryHour, summaryMinute)
            postMessage("Notification settings saved")
        }
    }

    fun setStrictForegroundMonitor(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setStrictForegroundMonitor(enabled)
            if (enabled) {
                MonitorForegroundService.start(app)
                postMessage("Optional foreground monitor started")
            } else {
                MonitorForegroundService.stop(app)
                postMessage("Optional foreground monitor stopped")
            }
        }
    }

    fun setFallbackWhenDetectionWeak(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setFallbackWhenDetectionWeak(enabled)
            postMessage(if (enabled) "Whole-app fallback enabled" else "Short-video-only detection active")
        }
    }

    fun verifySettingsPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(pinManager.verifyForSettingsChange(pin))
        }
    }

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(repo.exportLocalJson())
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllTrackingData()
            refreshAll()
            postMessage("Local tracking history cleared")
        }
    }
}
