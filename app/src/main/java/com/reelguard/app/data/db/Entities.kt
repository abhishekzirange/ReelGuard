package com.reelguard.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "app_usage",
    primaryKeys = ["dayKey", "packageName"],
    indices = [Index("dayKey")]
)
data class AppUsageEntity(
    val dayKey: String,
    val packageName: String,
    val appLabel: String,
    val foregroundMs: Long,
    val openCount: Int,
    val isSocialMedia: Boolean,
    val lastUpdatedEpochMs: Long
)

@Entity(
    tableName = "short_video_sessions",
    indices = [Index("dayKey"), Index("packageName")]
)
data class ShortVideoSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val packageName: String,
    val platform: String,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationMs: Long,
    val estimatedVideos: Int,
    val detectionSource: String,
    val confidenceLevel: String,
    val isManualEntry: Boolean = false
)

@Entity(tableName = "limit_rules")
data class LimitRuleEntity(
    @PrimaryKey val ruleId: String,
    val displayName: String,
    val packageName: String?,
    val targetType: String,
    val weekdayLimitMin: Int,
    val weekendLimitMin: Int,
    val warningFirstPct: Int = 75,
    val warningSecondPct: Int = 90,
    val blockThresholdPct: Int = 100,
    val enabled: Boolean = true,
    val blockingMode: String,
    val fallbackToWholeApp: Boolean = false
)

@Entity(
    tableName = "restriction_events",
    indices = [Index("dayKey"), Index("timestampMs")]
)
data class RestrictionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val timestampMs: Long,
    val ruleId: String,
    val packageName: String,
    val eventType: String,
    val durationUsedMin: Int,
    val limitMin: Int,
    val usedTrustedPin: Boolean = false,
    val note: String = ""
)

@Entity(tableName = "daily_snapshots")
data class DailySnapshotEntity(
    @PrimaryKey val dayKey: String,
    val totalScreenMs: Long,
    val socialMs: Long,
    val shortsReelsMs: Long,
    val estimatedVideos: Int,
    val totalOpens: Int,
    val blocksTriggered: Int,
    val overridesUsed: Int,
    val bypassAttempts: Int,
    val baselineMs: Long,
    val limitMet: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "monitored_apps")
data class MonitoredAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val category: String,
    val isCustom: Boolean = false,
    val enabled: Boolean = true
)
