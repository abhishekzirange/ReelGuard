package com.reelguard.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReelGuardDao {

    // App usage
    @Query("SELECT * FROM app_usage WHERE dayKey = :dayKey ORDER BY foregroundMs DESC")
    fun observeAppUsage(dayKey: String): Flow<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE dayKey = :dayKey ORDER BY foregroundMs DESC")
    suspend fun getAppUsage(dayKey: String): List<AppUsageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppUsage(items: List<AppUsageEntity>)

    // Short video sessions
    @Query("SELECT * FROM short_video_sessions WHERE dayKey = :dayKey ORDER BY startedAtMs DESC")
    fun observeShortVideoSessions(dayKey: String): Flow<List<ShortVideoSessionEntity>>

    @Query("SELECT * FROM short_video_sessions WHERE dayKey = :dayKey ORDER BY startedAtMs DESC")
    suspend fun getShortVideoSessions(dayKey: String): List<ShortVideoSessionEntity>

    @Query("SELECT * FROM short_video_sessions ORDER BY startedAtMs DESC LIMIT :limit")
    fun observeRecentShortVideoSessions(limit: Int = 200): Flow<List<ShortVideoSessionEntity>>

    @Insert
    suspend fun insertShortVideoSession(session: ShortVideoSessionEntity): Long

    @Query("UPDATE short_video_sessions SET endedAtMs = :endedAtMs, durationMs = :durationMs, estimatedVideos = :estimatedVideos WHERE id = :id")
    suspend fun updateShortVideoSession(id: Long, endedAtMs: Long, durationMs: Long, estimatedVideos: Int)

    @Query("DELETE FROM short_video_sessions WHERE id = :id")
    suspend fun deleteShortVideoSession(id: Long)

    // Limit rules
    @Query("SELECT * FROM limit_rules ORDER BY rowid ASC")
    fun observeLimitRules(): Flow<List<LimitRuleEntity>>

    @Query("SELECT * FROM limit_rules ORDER BY rowid ASC")
    suspend fun getLimitRules(): List<LimitRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLimitRules(rules: List<LimitRuleEntity>)

    @Update
    suspend fun updateLimitRule(rule: LimitRuleEntity)

    // Restriction events
    @Query("SELECT * FROM restriction_events WHERE dayKey = :dayKey ORDER BY timestampMs DESC")
    fun observeEventsForDay(dayKey: String): Flow<List<RestrictionEventEntity>>

    @Query("SELECT * FROM restriction_events WHERE dayKey = :dayKey ORDER BY timestampMs DESC")
    suspend fun getEventsForDay(dayKey: String): List<RestrictionEventEntity>

    @Query("SELECT * FROM restriction_events ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentEvents(limit: Int = 250): Flow<List<RestrictionEventEntity>>

    @Query("SELECT COUNT(*) FROM restriction_events WHERE dayKey = :dayKey AND ruleId = :ruleId AND eventType = :eventType")
    suspend fun countEventsForRule(dayKey: String, ruleId: String, eventType: String): Int

    @Query("SELECT COUNT(*) FROM restriction_events WHERE dayKey = :dayKey AND eventType = :eventType")
    suspend fun countEventsForDay(dayKey: String, eventType: String): Int

    @Insert
    suspend fun insertEvent(event: RestrictionEventEntity): Long

    // Daily snapshots
    @Query("SELECT * FROM daily_snapshots ORDER BY dayKey DESC LIMIT :limit")
    fun observeRecentSnapshots(limit: Int = 90): Flow<List<DailySnapshotEntity>>

    @Query("SELECT * FROM daily_snapshots ORDER BY dayKey DESC LIMIT :limit")
    suspend fun getRecentSnapshots(limit: Int = 90): List<DailySnapshotEntity>

    @Query("SELECT * FROM daily_snapshots WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getSnapshot(dayKey: String): DailySnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: DailySnapshotEntity)

    // Monitored social apps
    @Query("SELECT * FROM monitored_apps ORDER BY appLabel ASC")
    fun observeMonitoredApps(): Flow<List<MonitoredAppEntity>>

    @Query("SELECT * FROM monitored_apps WHERE enabled = 1")
    suspend fun getEnabledMonitoredApps(): List<MonitoredAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonitoredApps(apps: List<MonitoredAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonitoredApp(app: MonitoredAppEntity)

    @Query("DELETE FROM monitored_apps WHERE packageName = :packageName AND isCustom = 1")
    suspend fun deleteCustomMonitoredApp(packageName: String)

    // Clear history data
    @Query("DELETE FROM app_usage")
    suspend fun clearAppUsage()

    @Query("DELETE FROM short_video_sessions")
    suspend fun clearShortVideoSessions()

    @Query("DELETE FROM restriction_events")
    suspend fun clearRestrictionEvents()

    @Query("DELETE FROM daily_snapshots")
    suspend fun clearDailySnapshots()
}
