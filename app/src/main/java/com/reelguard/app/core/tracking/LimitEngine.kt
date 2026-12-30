package com.reelguard.app.core.tracking

import com.reelguard.app.core.model.BlockingMode
import com.reelguard.app.core.model.LimitStatus
import com.reelguard.app.core.model.LimitTargetType
import com.reelguard.app.core.model.RuleEvaluation
import com.reelguard.app.core.model.RuleIds

data class RuleSpec(
    val ruleId: String,
    val displayName: String,
    val packageName: String?,
    val targetType: LimitTargetType,
    val weekdayLimitMin: Int,
    val weekendLimitMin: Int,
    val warningFirstPct: Int = 75,
    val warningSecondPct: Int = 90,
    val blockThresholdPct: Int = 100,
    val enabled: Boolean = true,
    val blockingMode: BlockingMode = BlockingMode.SHORT_VIDEO_ONLY,
    val fallbackToWholeApp: Boolean = false
)

data class UsageSnapshotForEval(
    val totalScreenMs: Long,
    val socialTotalMs: Long,
    val appUsageByPackageMs: Map<String, Long>,
    val shortVideoByPackageMs: Map<String, Long>,
    val totalShortVideoMs: Long
)

data class BlockDecision(
    val shouldBlock: Boolean,
    val triggeredRule: RuleEvaluation?,
    val useShortVideoBackOnly: Boolean,
    val reason: String
)

/**
 * Pure domain rule evaluator supporting weekday/weekend limits, warning thresholds,
 * pause windows, active overrides, and fallback from short-video-only to whole-app blocking.
 */
class LimitEngine {

    fun evaluateAll(
        rules: List<RuleSpec>,
        usage: UsageSnapshotForEval,
        isWeekend: Boolean,
        nowEpochMs: Long,
        pauseUntilEpochMs: Long,
        activeOverrideRules: Map<String, Long> = emptyMap()
    ): List<RuleEvaluation> {
        val isPaused = pauseUntilEpochMs > nowEpochMs
        return rules.map { rule ->
            evaluateRule(
                rule = rule,
                usage = usage,
                isWeekend = isWeekend,
                nowEpochMs = nowEpochMs,
                isPaused = isPaused,
                overrideUntilMs = activeOverrideRules[rule.ruleId] ?: 0L
            )
        }
    }

    fun evaluateRule(
        rule: RuleSpec,
        usage: UsageSnapshotForEval,
        isWeekend: Boolean,
        nowEpochMs: Long,
        isPaused: Boolean,
        overrideUntilMs: Long = 0L
    ): RuleEvaluation {
        val limitMin = (if (isWeekend) rule.weekendLimitMin else rule.weekdayLimitMin).coerceAtLeast(1)
        val limitMs = limitMin * 60_000L
        val usedMs = usedMsForRule(rule, usage).coerceAtLeast(0L)
        val pct = (usedMs.toFloat() / limitMs.toFloat()) * 100f
        val remainingMs = (limitMs - usedMs).coerceAtLeast(0L)

        val status = when {
            !rule.enabled -> LimitStatus.OK
            isPaused || overrideUntilMs > nowEpochMs -> LimitStatus.PAUSED
            pct >= rule.blockThresholdPct -> LimitStatus.LIMIT_REACHED
            pct >= rule.warningSecondPct -> LimitStatus.WARNING_SECOND
            pct >= rule.warningFirstPct -> LimitStatus.WARNING_FIRST
            else -> LimitStatus.OK
        }

        return RuleEvaluation(
            ruleId = rule.ruleId,
            displayName = rule.displayName,
            packageName = rule.packageName,
            targetType = rule.targetType,
            usedMs = usedMs,
            limitMinutes = limitMin,
            percentUsed = pct,
            remainingMs = remainingMs,
            status = status,
            blockingMode = rule.blockingMode,
            fallbackToWholeApp = rule.fallbackToWholeApp,
            isEnabled = rule.enabled,
            isWeekend = isWeekend
        )
    }

    private fun usedMsForRule(rule: RuleSpec, usage: UsageSnapshotForEval): Long {
        return when (rule.targetType) {
            LimitTargetType.DEVICE_TOTAL -> usage.totalScreenMs
            LimitTargetType.SOCIAL_TOTAL -> usage.socialTotalMs
            LimitTargetType.APP_TOTAL -> {
                val pkg = rule.packageName ?: return 0L
                when (pkg) {
                    TrackedApps.INSTAGRAM ->
                        (usage.appUsageByPackageMs[TrackedApps.INSTAGRAM] ?: 0L) +
                            (usage.appUsageByPackageMs[TrackedApps.INSTAGRAM_LITE] ?: 0L)
                    TrackedApps.FACEBOOK ->
                        (usage.appUsageByPackageMs[TrackedApps.FACEBOOK] ?: 0L) +
                            (usage.appUsageByPackageMs[TrackedApps.FACEBOOK_LITE] ?: 0L)
                    else -> usage.appUsageByPackageMs[pkg] ?: 0L
                }
            }
            LimitTargetType.SHORT_VIDEO -> {
                val pkg = rule.packageName ?: return usage.totalShortVideoMs
                when (pkg) {
                    TrackedApps.INSTAGRAM ->
                        (usage.shortVideoByPackageMs[TrackedApps.INSTAGRAM] ?: 0L) +
                            (usage.shortVideoByPackageMs[TrackedApps.INSTAGRAM_LITE] ?: 0L)
                    TrackedApps.FACEBOOK ->
                        (usage.shortVideoByPackageMs[TrackedApps.FACEBOOK] ?: 0L) +
                            (usage.shortVideoByPackageMs[TrackedApps.FACEBOOK_LITE] ?: 0L)
                    else -> usage.shortVideoByPackageMs[pkg] ?: 0L
                }
            }
        }
    }

    /**
     * Decides whether the current foreground app (and whether a short-video interface is visible)
     * should be blocked right now.
     */
    fun decideBlock(
        foregroundPackage: String,
        isInShortVideoInterface: Boolean,
        evaluations: List<RuleEvaluation>,
        isMonitoredSocialApp: Boolean,
        homeLauncherPackages: Set<String> = emptySet(),
        shortVideoDetectionReliable: Boolean = true
    ): BlockDecision {
        if (TrackedApps.isExemptPackage(foregroundPackage, homeLauncherPackages)) {
            return BlockDecision(false, null, false, "exempt_system_or_emergency_app")
        }

        val matchingPackageMatch = { eval: RuleEvaluation ->
            val p = eval.packageName
            when {
                p == null -> false
                p == foregroundPackage -> true
                p == TrackedApps.INSTAGRAM && foregroundPackage == TrackedApps.INSTAGRAM_LITE -> true
                p == TrackedApps.FACEBOOK && foregroundPackage == TrackedApps.FACEBOOK_LITE -> true
                else -> false
            }
        }

        // 1. Check short-video specific rule first if inside a short-video screen OR fallback whole-app is enabled.
        val shortRule = evaluations.firstOrNull {
            it.targetType == LimitTargetType.SHORT_VIDEO && it.isBlocked && matchingPackageMatch(it)
        }
        if (shortRule != null) {
            val forceWholeApp = shortRule.blockingMode == BlockingMode.APP_BLOCK ||
                shortRule.fallbackToWholeApp ||
                !shortVideoDetectionReliable
            if (isInShortVideoInterface) {
                return BlockDecision(
                    shouldBlock = true,
                    triggeredRule = shortRule,
                    useShortVideoBackOnly = shortRule.blockingMode == BlockingMode.SHORT_VIDEO_ONLY && !shortRule.fallbackToWholeApp,
                    reason = "short_video_limit_reached"
                )
            } else if (forceWholeApp) {
                return BlockDecision(
                    shouldBlock = true,
                    triggeredRule = shortRule,
                    useShortVideoBackOnly = false,
                    reason = "short_video_fallback_whole_app_block"
                )
            }
        }

        // 2. App-level limit reached
        val appRule = evaluations.firstOrNull {
            it.targetType == LimitTargetType.APP_TOTAL && it.isBlocked && matchingPackageMatch(it)
        }
        if (appRule != null) {
            return BlockDecision(
                shouldBlock = true,
                triggeredRule = appRule,
                useShortVideoBackOnly = false,
                reason = "app_limit_reached"
            )
        }

        // 3. Total social media limit reached (only blocks monitored social apps)
        if (isMonitoredSocialApp) {
            val socialRule = evaluations.firstOrNull {
                it.targetType == LimitTargetType.SOCIAL_TOTAL && it.isBlocked
            }
            if (socialRule != null) {
                return BlockDecision(
                    shouldBlock = true,
                    triggeredRule = socialRule,
                    useShortVideoBackOnly = false,
                    reason = "social_total_limit_reached"
                )
            }
        }

        // 4. Total phone screen time limit reached (blocks monitored/non-essential apps; never blocks emergency/system)
        if (isMonitoredSocialApp) {
            val deviceRule = evaluations.firstOrNull {
                it.targetType == LimitTargetType.DEVICE_TOTAL && it.isBlocked
            }
            if (deviceRule != null) {
                return BlockDecision(
                    shouldBlock = true,
                    triggeredRule = deviceRule,
                    useShortVideoBackOnly = false,
                    reason = "device_screen_time_limit_reached"
                )
            }
        }

        return BlockDecision(false, null, false, "within_limits")
    }

    fun defaultRules(): List<RuleSpec> = listOf(
        RuleSpec(
            ruleId = RuleIds.YOUTUBE_SHORTS,
            displayName = "YouTube Shorts",
            packageName = TrackedApps.YOUTUBE,
            targetType = LimitTargetType.SHORT_VIDEO,
            weekdayLimitMin = 20,
            weekendLimitMin = 30,
            blockingMode = BlockingMode.SHORT_VIDEO_ONLY
        ),
        RuleSpec(
            ruleId = RuleIds.INSTAGRAM_REELS,
            displayName = "Instagram Reels",
            packageName = TrackedApps.INSTAGRAM,
            targetType = LimitTargetType.SHORT_VIDEO,
            weekdayLimitMin = 15,
            weekendLimitMin = 25,
            blockingMode = BlockingMode.SHORT_VIDEO_ONLY
        ),
        RuleSpec(
            ruleId = RuleIds.INSTAGRAM_TOTAL,
            displayName = "Instagram Overall",
            packageName = TrackedApps.INSTAGRAM,
            targetType = LimitTargetType.APP_TOTAL,
            weekdayLimitMin = 30,
            weekendLimitMin = 45,
            blockingMode = BlockingMode.APP_BLOCK
        ),
        RuleSpec(
            ruleId = RuleIds.YOUTUBE_TOTAL,
            displayName = "YouTube Overall",
            packageName = TrackedApps.YOUTUBE,
            targetType = LimitTargetType.APP_TOTAL,
            weekdayLimitMin = 45,
            weekendLimitMin = 60,
            blockingMode = BlockingMode.APP_BLOCK
        ),
        RuleSpec(
            ruleId = RuleIds.FACEBOOK_TOTAL,
            displayName = "Facebook Overall",
            packageName = TrackedApps.FACEBOOK,
            targetType = LimitTargetType.APP_TOTAL,
            weekdayLimitMin = 30,
            weekendLimitMin = 45,
            blockingMode = BlockingMode.APP_BLOCK
        ),
        RuleSpec(
            ruleId = RuleIds.SOCIAL_TOTAL,
            displayName = "Total Social Media",
            packageName = null,
            targetType = LimitTargetType.SOCIAL_TOTAL,
            weekdayLimitMin = 90,
            weekendLimitMin = 120,
            blockingMode = BlockingMode.APP_BLOCK
        ),
        RuleSpec(
            ruleId = RuleIds.DEVICE_TOTAL,
            displayName = "Total Phone Screen Time",
            packageName = null,
            targetType = LimitTargetType.DEVICE_TOTAL,
            weekdayLimitMin = 240,
            weekendLimitMin = 300,
            blockingMode = BlockingMode.APP_BLOCK
        )
    )
}
