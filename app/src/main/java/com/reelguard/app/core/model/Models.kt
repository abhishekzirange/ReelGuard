package com.reelguard.app.core.model

enum class BlockingMode {
    APP_BLOCK,
    SHORT_VIDEO_ONLY
}

enum class LimitTargetType {
    SHORT_VIDEO,
    APP_TOTAL,
    SOCIAL_TOTAL,
    DEVICE_TOTAL
}

enum class LimitStatus {
    OK,
    WARNING_FIRST,
    WARNING_SECOND,
    LIMIT_REACHED,
    PAUSED
}

enum class DetectionConfidence {
    HIGH,
    MEDIUM,
    LOW_FALLBACK,
    MANUAL
}

enum class RestrictionEventType {
    WARNING_75,
    WARNING_90,
    LIMIT_REACHED,
    BLOCK_TRIGGERED,
    TEMP_BACK_BLOCK,
    OVERRIDE_GRANTED,
    OVERRIDE_DENIED,
    BYPASS_ATTEMPT,
    PAUSE_STARTED
}

object RuleIds {
    const val YOUTUBE_SHORTS = "youtube_shorts"
    const val INSTAGRAM_REELS = "instagram_reels"
    const val INSTAGRAM_TOTAL = "instagram_total"
    const val YOUTUBE_TOTAL = "youtube_total"
    const val FACEBOOK_TOTAL = "facebook_total"
    const val SOCIAL_TOTAL = "social_total"
    const val DEVICE_TOTAL = "device_total"
}

data class RuleEvaluation(
    val ruleId: String,
    val displayName: String,
    val packageName: String?,
    val targetType: LimitTargetType,
    val usedMs: Long,
    val limitMinutes: Int,
    val percentUsed: Float,
    val remainingMs: Long,
    val status: LimitStatus,
    val blockingMode: BlockingMode,
    val fallbackToWholeApp: Boolean,
    val isEnabled: Boolean,
    val isWeekend: Boolean
) {
    val limitMs: Long get() = limitMinutes * 60_000L
    val isBlocked: Boolean get() = status == LimitStatus.LIMIT_REACHED
}

data class PermissionSnapshot(
    val hasUsageStats: Boolean,
    val hasAccessibility: Boolean,
    val hasOverlay: Boolean,
    val hasNotifications: Boolean,
    val isLiteEdition: Boolean = false
) {
    val coreTrackingReady: Boolean get() = if (isLiteEdition) hasUsageStats else hasUsageStats && hasAccessibility
    val totalCount: Int get() = if (isLiteEdition) 2 else 4
    val grantedCount: Int get() = if (isLiteEdition) {
        listOf(hasUsageStats, hasNotifications).count { it }
    } else {
        listOf(hasUsageStats, hasAccessibility, hasOverlay, hasNotifications).count { it }
    }
}

data class ShortVideoSignalInput(
    val packageName: String,
    val className: String = "",
    val viewIds: List<String> = emptyList(),
    val textsAndDescriptions: List<String> = emptyList(),
    val isScrollEvent: Boolean = false,
    val eventTimestampMs: Long = 0L
)

data class ShortVideoMatch(
    val isShortVideoInterface: Boolean,
    val platform: String,
    val confidence: DetectionConfidence,
    val matchedSignal: String
)

data class StreakDayStatus(
    val dayKey: String,
    val hasData: Boolean,
    val limitMet: Boolean,
    val totalScreenMs: Long,
    val shortsReelsMs: Long
)

data class StreakSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val daysTracked: Int,
    val daysMet: Int,
    val timeSavedVsBaselineMs: Long,
    val calendarDays: List<StreakDayStatus>
)
