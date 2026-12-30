package com.reelguard.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.reelguard.app.ReelGuardApp
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class DailyReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as ReelGuardApp
            val repo = app.container.repository
            val prefs = repo.prefs.current()
            val state = repo.syncTodayUsage()

            if (prefs.notificationsDailySummaryEnabled) {
                val totalStr = repo.dateCalc.formatDurationShort(state.totalScreenMs)
                val shortStr = repo.dateCalc.formatDurationShort(state.totalShortsReelsMs)
                val savedStr = repo.dateCalc.formatDurationShort(state.timeSavedVsBaselineMs)
                val title = if (state.blocksTriggeredToday == 0 && state.overridesUsedToday == 0) {
                    "Daily Discipline Report · On Track"
                } else {
                    "Daily Discipline Report · ${state.blocksTriggeredToday} blocks"
                }
                val body = "Screen time: $totalStr · Shorts/Reels: $shortStr (est. ${state.estimatedVideos} videos) · Saved vs baseline: $savedStr."
                NotificationHelper.showDailySummary(applicationContext, title, body)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "reelguard_daily_report"

        fun schedule(context: Context, targetHour: Int, targetMinute: Int) {
            val now = LocalDateTime.now()
            val targetTime = LocalTime.of(targetHour.coerceIn(0, 23), targetMinute.coerceIn(0, 59))
            var nextRun = now.toLocalDate().atTime(targetTime)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

            val request = PeriodicWorkRequestBuilder<DailyReportWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
