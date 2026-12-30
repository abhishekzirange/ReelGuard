package com.reelguard.app.data.repository

import android.content.Context
import com.reelguard.app.core.model.BlockingMode
import com.reelguard.app.core.model.DetectionConfidence
import com.reelguard.app.core.model.LimitStatus
import com.reelguard.app.core.model.LimitTargetType
import com.reelguard.app.core.model.RestrictionEventType
import com.reelguard.app.core.model.RuleEvaluation
import com.reelguard.app.core.model.StreakSummary
import com.reelguard.app.core.time.DateResetCalculator
import com.reelguard.app.core.tracking.BlockDecision
import com.reelguard.app.core.tracking.LimitEngine
import com.reelguard.app.core.tracking.RuleSpec
import com.reelguard.app.core.tracking.ShortVideoDetector
import com.reelguard.app.core.tracking.StreakCalculator
import com.reelguard.app.core.tracking.TrackedApps
import com.reelguard.app.core.tracking.UsageSnapshotForEval
import com.reelguard.app.data.db.AppUsageEntity
import com.reelguard.app.data.db.DailySnapshotEntity
import com.reelguard.app.data.db.LimitRuleEntity
import com.reelguard.app.data.db.MonitoredAppEntity
import com.reelguard.app.data.db.ReelGuardDao
import com.reelguard.app.data.db.RestrictionEventEntity
import com.reelguard.app.data.db.ShortVideoSessionEntity
import com.reelguard.app.data.prefs.AppPreferences
import com.reelguard.app.data.prefs.PreferencesRepository
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.data.usage.UsageStatsRepository
import com.reelguard.app.service.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DayLiveState(
    val dayKey: String,
    val appUsage: List<AppUsageEntity>,
    val shortVideoSessions: List<ShortVideoSessionEntity>,
    val evaluations: List<RuleEvaluation>,
    val totalScreenMs: Long,
    val socialTotalMs: Long,
    val totalShortsReelsMs: Long,
    val estimatedVideos: Int,
    val totalAppOpens: Int,
    val blocksTriggeredToday: Int,
    val overridesUsedToday: Int,
    val bypassAttemptsToday: Int,
    val isWeekend: Boolean,
    val isPaused: Boolean,
    val pauseUntilEpochMs: Long,
    val timeSavedVsBaselineMs: Long
)

class ReelGuardRepository(
    private val context: Context,
    private val dao: ReelGuardDao,
    val prefs: PreferencesRepository,
    val usageStats: UsageStatsRepository,
    val dateCalc: DateResetCalculator = DateResetCalculator(),
    val limitEngine: LimitEngine = LimitEngine(),
    val shortVideoDetector: ShortVideoDetector = ShortVideoDetector(),
    val streakCalculator: StreakCalculator = StreakCalculator()
) {
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getLimitRules().isEmpty()) {
            val defaults = limitEngine.defaultRules().map { it.toEntity() }
            dao.upsertLimitRules(defaults)
        }
        val existingApps = dao.getEnabledMonitoredApps()
        if (existingApps.isEmpty()) {
            val defaults = TrackedApps.DEFAULT_SOCIAL_PACKAGES.map { (pkg, label) ->
                val cat = if (pkg in TrackedApps.SHORT_VIDEO_PACKAGES) "Short Video & Social" else "Social"
                MonitoredAppEntity(packageName = pkg, appLabel = label, category = cat, isCustom = false, enabled = true)
            }
            dao.upsertMonitoredApps(defaults)
        }
    }

    suspend fun currentDayKey(nowMs: Long = System.currentTimeMillis()): String {
        val p = prefs.current()
        return dateCalc.dayKey(nowMs, p.resetHour, p.resetMinute)
    }

    /**
     * Pulls latest real usage from UsageStatsManager, merges with persisted Room rows
     * (never discarding higher persisted totals across restarts), updates DailySnapshot,
     * and dispatches deduplicated threshold notifications.
     */
    suspend fun syncTodayUsage(nowMs: Long = System.currentTimeMillis()): DayLiveState = withContext(Dispatchers.IO) {
        ensureSeeded()
        val p = prefs.current()
        val dayKey = dateCalc.dayKey(nowMs, p.resetHour, p.resetMinute)
        val dayStart = dateCalc.dayStartEpochMs(dayKey, p.resetHour, p.resetMinute)

        // If logical day rolled over, finalize yesterday's snapshot first.
        if (p.lastSyncedDayKey.isNotBlank() && p.lastSyncedDayKey != dayKey) {
            finalizeDaySnapshot(p.lastSyncedDayKey, p)
        }

        val enabledSocialSet = dao.getEnabledMonitoredApps().map { it.packageName }.toSet()
        val existingMap = dao.getAppUsage(dayKey).associateBy { it.packageName }

        val freshRecords = if (PermissionHelper.hasUsageStatsPermission(context)) {
            usageStats.queryWindowUsage(dayStart, nowMs)
        } else {
            emptyList()
        }

        if (freshRecords.isNotEmpty()) {
            val merged = freshRecords.map { rec ->
                val prev = existingMap[rec.packageName]
                AppUsageEntity(
                    dayKey = dayKey,
                    packageName = rec.packageName,
                    appLabel = rec.appLabel,
                    foregroundMs = maxOf(prev?.foregroundMs ?: 0L, rec.foregroundMs),
                    openCount = maxOf(prev?.openCount ?: 0, rec.openCount),
                    isSocialMedia = rec.packageName in enabledSocialSet,
                    lastUpdatedEpochMs = nowMs
                )
            }
            dao.upsertAppUsage(merged)
        }

        prefs.setLastSyncedDayKey(dayKey)
        val state = computeDayState(dayKey, nowMs, p)
        upsertSnapshotFromState(state, p, nowMs)
        checkAndEmitThresholdNotifications(state, p)
        state
    }

    suspend fun computeDayState(
        dayKey: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        cachedPrefs: AppPreferences? = null
    ): DayLiveState = withContext(Dispatchers.IO) {
        ensureSeeded()
        val p = cachedPrefs ?: prefs.current()
        val effectiveDay = dayKey ?: dateCalc.dayKey(nowMs, p.resetHour, p.resetMinute)
        val appUsage = dao.getAppUsage(effectiveDay)
        val shortSessions = dao.getShortVideoSessions(effectiveDay)
        val rules = dao.getLimitRules().map { it.toSpec() }
        val events = dao.getEventsForDay(effectiveDay)
        val activeOverrides = prefs.getActiveOverrides(nowMs)
        val isWeekend = dateCalc.isWeekendDayKey(effectiveDay)

        val enabledSocial = dao.getEnabledMonitoredApps().map { it.packageName }.toSet()
        val totalScreenMs = appUsage.sumOf { it.foregroundMs }
        val socialTotalMs = appUsage.filter { it.packageName in enabledSocial || it.isSocialMedia }.sumOf { it.foregroundMs }
        val totalOpens = appUsage.sumOf { it.openCount }

        val byPackageMs = appUsage.associate { it.packageName to it.foregroundMs }
        val shortByPkg = shortSessions.groupBy { it.packageName }.mapValues { (_, list) -> list.sumOf { it.durationMs } }
        val totalShortsMs = shortSessions.sumOf { it.durationMs }
        val estVideos = shortSessions.sumOf { it.estimatedVideos }

        val evalInput = UsageSnapshotForEval(
            totalScreenMs = totalScreenMs,
            socialTotalMs = socialTotalMs,
            appUsageByPackageMs = byPackageMs,
            shortVideoByPackageMs = shortByPkg,
            totalShortVideoMs = totalShortsMs
        )

        val evaluations = limitEngine.evaluateAll(
            rules = rules,
            usage = evalInput,
            isWeekend = isWeekend,
            nowEpochMs = nowMs,
            pauseUntilEpochMs = p.pauseUntilEpochMs,
            activeOverrideRules = activeOverrides
        )

        val blocks = events.count {
            it.eventType == RestrictionEventType.BLOCK_TRIGGERED.name ||
                it.eventType == RestrictionEventType.TEMP_BACK_BLOCK.name
        }
        val overrides = events.count { it.eventType == RestrictionEventType.OVERRIDE_GRANTED.name }
        val bypass = events.count {
            it.eventType == RestrictionEventType.BYPASS_ATTEMPT.name ||
                it.eventType == RestrictionEventType.OVERRIDE_DENIED.name ||
                it.eventType == RestrictionEventType.BLOCK_TRIGGERED.name
        }

        val baselineMs = p.baselineDailyMinutes * 60_000L
        val timeSavedMs = (baselineMs - totalScreenMs).coerceAtLeast(0L)

        DayLiveState(
            dayKey = effectiveDay,
            appUsage = appUsage.sortedByDescending { it.foregroundMs },
            shortVideoSessions = shortSessions,
            evaluations = evaluations,
            totalScreenMs = totalScreenMs,
            socialTotalMs = socialTotalMs,
            totalShortsReelsMs = totalShortsMs,
            estimatedVideos = estVideos,
            totalAppOpens = totalOpens,
            blocksTriggeredToday = blocks,
            overridesUsedToday = overrides,
            bypassAttemptsToday = bypass,
            isWeekend = isWeekend,
            isPaused = p.pauseUntilEpochMs > nowMs,
            pauseUntilEpochMs = p.pauseUntilEpochMs,
            timeSavedVsBaselineMs = timeSavedMs
        )
    }

    suspend fun evaluateBlockingForForeground(
        foregroundPackage: String,
        isInShortVideoInterface: Boolean,
        shortVideoDetectionReliable: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<BlockDecision, DayLiveState> = withContext(Dispatchers.IO) {
        val state = computeDayState(nowMs = nowMs)
        val enabledSocial = dao.getEnabledMonitoredApps().map { it.packageName }.toSet()
        val launchers = PermissionHelper.getHomeLauncherPackages(context)
        val p = prefs.current()
        val reliable = shortVideoDetectionReliable && !p.fallbackWhenDetectionWeak

        val decision = limitEngine.decideBlock(
            foregroundPackage = foregroundPackage,
            isInShortVideoInterface = isInShortVideoInterface,
            evaluations = state.evaluations,
            isMonitoredSocialApp = foregroundPackage in enabledSocial,
            homeLauncherPackages = launchers,
            shortVideoDetectionReliable = reliable
        )
        decision to state
    }

    private suspend fun finalizeDaySnapshot(dayKey: String, p: AppPreferences) {
        val state = computeDayState(dayKey = dayKey, cachedPrefs = p)
        upsertSnapshotFromState(state, p, System.currentTimeMillis())
    }

    private suspend fun upsertSnapshotFromState(state: DayLiveState, p: AppPreferences, nowMs: Long) {
        val anyBlocked = state.evaluations.any { it.isEnabled && it.usedMs > it.limitMs }
        dao.upsertSnapshot(
            DailySnapshotEntity(
                dayKey = state.dayKey,
                totalScreenMs = state.totalScreenMs,
                socialMs = state.socialTotalMs,
                shortsReelsMs = state.totalShortsReelsMs,
                estimatedVideos = state.estimatedVideos,
                totalOpens = state.totalAppOpens,
                blocksTriggered = state.blocksTriggeredToday,
                overridesUsed = state.overridesUsedToday,
                bypassAttempts = state.bypassAttemptsToday,
                baselineMs = p.baselineDailyMinutes * 60_000L,
                limitMet = !anyBlocked && state.totalScreenMs > 0L,
                updatedAtMs = nowMs
            )
        )
    }

    private suspend fun checkAndEmitThresholdNotifications(state: DayLiveState, p: AppPreferences) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val now = System.currentTimeMillis()
        for (eval in state.evaluations) {
            if (!eval.isEnabled) continue
            when (eval.status) {
                LimitStatus.WARNING_FIRST -> if (p.notificationsWarningsEnabled) {
                    emitEventOnce(
                        state.dayKey, eval.ruleId, eval.packageName ?: "device",
                        RestrictionEventType.WARNING_75, eval, now,
                        "Reached ${eval.percentUsed.toInt()}% warning threshold"
                    ) {
                        NotificationHelper.showWarning(
                            context, eval.ruleId,
                            "${eval.displayName}: ${eval.percentUsed.toInt()}% used",
                            "${dateCalc.formatDurationShort(eval.usedMs)} of ${dateCalc.formatMinutesCompact(eval.limitMinutes)} limit used today."
                        )
                    }
                }
                LimitStatus.WARNING_SECOND -> if (p.notificationsWarningsEnabled) {
                    emitEventOnce(
                        state.dayKey, eval.ruleId, eval.packageName ?: "device",
                        RestrictionEventType.WARNING_90, eval, now,
                        "Reached ${eval.percentUsed.toInt()}% warning threshold"
                    ) {
                        NotificationHelper.showWarning(
                            context, eval.ruleId,
                            "${eval.displayName}: Almost at limit",
                            "${dateCalc.formatDurationShort(eval.remainingMs)} remaining before blocking activates."
                        )
                    }
                }
                LimitStatus.LIMIT_REACHED -> if (p.notificationsLimitReachedEnabled) {
                    emitEventOnce(
                        state.dayKey, eval.ruleId, eval.packageName ?: "device",
                        RestrictionEventType.LIMIT_REACHED, eval, now,
                        "Daily limit reached"
                    ) {
                        NotificationHelper.showLimitReached(
                            context, eval.ruleId,
                            "${eval.displayName} limit reached",
                            "Used ${dateCalc.formatDurationShort(eval.usedMs)} / ${dateCalc.formatMinutesCompact(eval.limitMinutes)}. Blocking active."
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    private suspend fun emitEventOnce(
        dayKey: String,
        ruleId: String,
        packageName: String,
        type: RestrictionEventType,
        eval: RuleEvaluation,
        nowMs: Long,
        note: String,
        onEmit: () -> Unit
    ) {
        val count = dao.countEventsForRule(dayKey, ruleId, type.name)
        if (count == 0) {
            dao.insertEvent(
                RestrictionEventEntity(
                    dayKey = dayKey,
                    timestampMs = nowMs,
                    ruleId = ruleId,
                    packageName = packageName,
                    eventType = type.name,
                    durationUsedMin = (eval.usedMs / 60_000L).toInt(),
                    limitMin = eval.limitMinutes,
                    note = note
                )
            )
            onEmit()
        }
    }

    suspend fun recordRestrictionEvent(
        ruleId: String,
        packageName: String,
        eventType: RestrictionEventType,
        durationUsedMin: Int,
        limitMin: Int,
        usedTrustedPin: Boolean = false,
        note: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val dayKey = currentDayKey(nowMs)
        dao.insertEvent(
            RestrictionEventEntity(
                dayKey = dayKey,
                timestampMs = nowMs,
                ruleId = ruleId,
                packageName = packageName,
                eventType = eventType.name,
                durationUsedMin = durationUsedMin,
                limitMin = limitMin,
                usedTrustedPin = usedTrustedPin,
                note = note
            )
        )
    }

    suspend fun overridesUsedToday(nowMs: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        val dayKey = currentDayKey(nowMs)
        dao.countEventsForDay(dayKey, RestrictionEventType.OVERRIDE_GRANTED.name)
    }

    suspend fun startShortVideoSession(
        packageName: String,
        platform: String,
        confidence: DetectionConfidence,
        source: String,
        nowMs: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val dayKey = currentDayKey(nowMs)
        dao.insertShortVideoSession(
            ShortVideoSessionEntity(
                dayKey = dayKey,
                packageName = packageName,
                platform = platform,
                startedAtMs = nowMs,
                endedAtMs = nowMs,
                durationMs = 0L,
                estimatedVideos = 1,
                detectionSource = source,
                confidenceLevel = confidence.name,
                isManualEntry = false
            )
        )
    }

    suspend fun updateShortVideoSession(id: Long, endedAtMs: Long, durationMs: Long, estimatedVideos: Int) =
        withContext(Dispatchers.IO) {
            dao.updateShortVideoSession(id, endedAtMs, durationMs.coerceAtLeast(0L), estimatedVideos.coerceAtLeast(0))
        }

    suspend fun addManualShortVideoEntry(
        packageName: String,
        durationMinutes: Int,
        estimatedVideos: Int,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val dayKey = currentDayKey(nowMs)
        val durationMs = durationMinutes.coerceIn(1, 360) * 60_000L
        val videos = if (estimatedVideos > 0) estimatedVideos else shortVideoDetector.estimateVideosFromDuration(durationMs)
        dao.insertShortVideoSession(
            ShortVideoSessionEntity(
                dayKey = dayKey,
                packageName = packageName,
                platform = TrackedApps.platformDisplayName(packageName),
                startedAtMs = nowMs - durationMs,
                endedAtMs = nowMs,
                durationMs = durationMs,
                estimatedVideos = videos,
                detectionSource = "manual_user_log",
                confidenceLevel = DetectionConfidence.MANUAL.name,
                isManualEntry = true
            )
        )
        syncTodayUsage(nowMs)
    }

    suspend fun deleteShortVideoSession(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteShortVideoSession(id)
    }

    suspend fun updateRule(rule: LimitRuleEntity) = withContext(Dispatchers.IO) {
        dao.updateLimitRule(rule)
    }

    suspend fun setMonitoredAppEnabled(packageName: String, label: String, enabled: Boolean, isCustom: Boolean = false) =
        withContext(Dispatchers.IO) {
            dao.upsertMonitoredApp(
                MonitoredAppEntity(
                    packageName = packageName,
                    appLabel = label,
                    category = if (packageName in TrackedApps.SHORT_VIDEO_PACKAGES) "Short Video & Social" else if (isCustom) "Custom" else "Social",
                    isCustom = isCustom,
                    enabled = enabled
                )
            )
        }

    suspend fun removeCustomMonitoredApp(packageName: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomMonitoredApp(packageName)
    }

    fun observeRules(): Flow<List<LimitRuleEntity>> = dao.observeLimitRules()
    fun observeMonitoredApps(): Flow<List<MonitoredAppEntity>> = dao.observeMonitoredApps()
    fun observeRecentEvents(limit: Int = 200): Flow<List<RestrictionEventEntity>> = dao.observeRecentEvents(limit)
    fun observeRecentShortSessions(limit: Int = 200): Flow<List<ShortVideoSessionEntity>> = dao.observeRecentShortVideoSessions(limit)
    fun observeSnapshots(limit: Int = 60): Flow<List<DailySnapshotEntity>> = dao.observeRecentSnapshots(limit)

    fun observeStreakSummary(days: Int = 28): Flow<StreakSummary> {
        return combine(dao.observeRecentSnapshots(90), prefs.preferencesFlow) { snapshots, p ->
            val now = System.currentTimeMillis()
            val todayKey = dateCalc.dayKey(now, p.resetHour, p.resetMinute)
            val orderedKeys = dateCalc.recentDayKeys(now, p.resetHour, p.resetMinute, days)
            val map = snapshots.associate {
                it.dayKey to StreakCalculator.SnapshotRecord(
                    dayKey = it.dayKey,
                    totalScreenMs = it.totalScreenMs,
                    shortsReelsMs = it.shortsReelsMs,
                    baselineMs = it.baselineMs,
                    limitMet = it.limitMet
                )
            }
            streakCalculator.calculate(
                orderedRecentDayKeys = orderedKeys,
                recordsByDay = map,
                defaultBaselineMs = p.baselineDailyMinutes * 60_000L,
                todayKey = todayKey
            )
        }
    }

    suspend fun exportLocalJson(): String = withContext(Dispatchers.IO) {
        val snapshots = dao.getRecentSnapshots(90)
        val rules = dao.getLimitRules()
        val today = currentDayKey()
        val events = dao.getEventsForDay(today)
        val sessions = dao.getShortVideoSessions(today)

        val root = JSONObject().apply {
            put("app", "ReelGuard")
            put("exportedAt", System.currentTimeMillis())
            put("privacyNote", "Exported locally on device. Contains zero cloud or account identifiers.")
            put("dailySnapshots", JSONArray().apply {
                snapshots.forEach { s ->
                    put(JSONObject().apply {
                        put("dayKey", s.dayKey)
                        put("totalScreenMinutes", s.totalScreenMs / 60_000L)
                        put("socialMinutes", s.socialMs / 60_000L)
                        put("shortsReelsMinutes", s.shortsReelsMs / 60_000L)
                        put("estimatedVideos", s.estimatedVideos)
                        put("blocksTriggered", s.blocksTriggered)
                        put("overridesUsed", s.overridesUsed)
                        put("limitMet", s.limitMet)
                    })
                }
            })
            put("rules", JSONArray().apply {
                rules.forEach { r ->
                    put(JSONObject().apply {
                        put("ruleId", r.ruleId)
                        put("displayName", r.displayName)
                        put("weekdayLimitMin", r.weekdayLimitMin)
                        put("weekendLimitMin", r.weekendLimitMin)
                        put("blockingMode", r.blockingMode)
                        put("enabled", r.enabled)
                    })
                }
            })
            put("todayShortVideoSessions", sessions.size)
            put("todayRestrictionEvents", events.size)
        }
        root.toString(2)
    }

    suspend fun clearAllTrackingData() = withContext(Dispatchers.IO) {
        dao.clearAppUsage()
        dao.clearShortVideoSessions()
        dao.clearRestrictionEvents()
        dao.clearDailySnapshots()
    }
}

fun LimitRuleEntity.toSpec(): RuleSpec = RuleSpec(
    ruleId = ruleId,
    displayName = displayName,
    packageName = packageName,
    targetType = runCatching { LimitTargetType.valueOf(targetType) }.getOrDefault(LimitTargetType.APP_TOTAL),
    weekdayLimitMin = weekdayLimitMin,
    weekendLimitMin = weekendLimitMin,
    warningFirstPct = warningFirstPct,
    warningSecondPct = warningSecondPct,
    blockThresholdPct = blockThresholdPct,
    enabled = enabled,
    blockingMode = runCatching { BlockingMode.valueOf(blockingMode) }.getOrDefault(BlockingMode.APP_BLOCK),
    fallbackToWholeApp = fallbackToWholeApp
)

fun RuleSpec.toEntity(): LimitRuleEntity = LimitRuleEntity(
    ruleId = ruleId,
    displayName = displayName,
    packageName = packageName,
    targetType = targetType.name,
    weekdayLimitMin = weekdayLimitMin,
    weekendLimitMin = weekendLimitMin,
    warningFirstPct = warningFirstPct,
    warningSecondPct = warningSecondPct,
    blockThresholdPct = blockThresholdPct,
    enabled = enabled,
    blockingMode = blockingMode.name,
    fallbackToWholeApp = fallbackToWholeApp
)
