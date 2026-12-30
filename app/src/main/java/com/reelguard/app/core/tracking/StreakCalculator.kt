package com.reelguard.app.core.tracking

import com.reelguard.app.core.model.StreakDayStatus
import com.reelguard.app.core.model.StreakSummary

/**
 * Computes discipline streaks, longest streak, and time saved vs the user's baseline.
 */
class StreakCalculator {

    data class SnapshotRecord(
        val dayKey: String,
        val totalScreenMs: Long,
        val shortsReelsMs: Long,
        val baselineMs: Long,
        val limitMet: Boolean
    )

    fun calculate(
        orderedRecentDayKeys: List<String>,
        recordsByDay: Map<String, SnapshotRecord>,
        defaultBaselineMs: Long,
        todayKey: String
    ): StreakSummary {
        val calendarDays = orderedRecentDayKeys.map { key ->
            val rec = recordsByDay[key]
            StreakDayStatus(
                dayKey = key,
                hasData = rec != null,
                limitMet = rec?.limitMet ?: false,
                totalScreenMs = rec?.totalScreenMs ?: 0L,
                shortsReelsMs = rec?.shortsReelsMs ?: 0L
            )
        }

        // Longest streak across all recorded days in chronological order.
        val sortedKeys = recordsByDay.keys.sorted()
        var longest = 0
        var running = 0
        var prevDate = ""
        for (key in sortedKeys) {
            val rec = recordsByDay[key] ?: continue
            if (rec.limitMet) {
                running = if (prevDate.isNotEmpty() && isNextCalendarDay(prevDate, key)) {
                    running + 1
                } else {
                    1
                }
                if (running > longest) longest = running
            } else {
                running = 0
            }
            prevDate = key
        }

        // Current streak walking backwards from today (if today isn't over/met yet, allow continuing from yesterday).
        var current = 0
        val descending = orderedRecentDayKeys.reversed()
        for ((index, key) in descending.withIndex()) {
            val rec = recordsByDay[key]
            if (rec == null) {
                if (index == 0 && key == todayKey) continue
                break
            }
            if (rec.limitMet) {
                current++
            } else {
                if (index == 0 && key == todayKey) {
                    // Today is still in progress or broken — check if strictly failed
                    // If user exceeded today, current streak breaks immediately.
                    current = 0
                }
                break
            }
        }

        val todayRecord = recordsByDay[todayKey]
        val timeSavedMs = if (todayRecord != null) {
            val baseline = if (todayRecord.baselineMs > 0L) todayRecord.baselineMs else defaultBaselineMs
            (baseline - todayRecord.totalScreenMs).coerceAtLeast(0L)
        } else {
            0L
        }

        val daysTracked = recordsByDay.size
        val daysMet = recordsByDay.values.count { it.limitMet }

        return StreakSummary(
            currentStreak = current,
            longestStreak = maxOf(longest, current),
            daysTracked = daysTracked,
            daysMet = daysMet,
            timeSavedVsBaselineMs = timeSavedMs,
            calendarDays = calendarDays
        )
    }

    private fun isNextCalendarDay(earlierKey: String, laterKey: String): Boolean {
        return try {
            val d1 = java.time.LocalDate.parse(earlierKey)
            val d2 = java.time.LocalDate.parse(laterKey)
            d1.plusDays(1) == d2
        } catch (_: Exception) {
            false
        }
    }
}
