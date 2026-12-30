package com.reelguard.app

import com.reelguard.app.core.tracking.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {

    private val calc = StreakCalculator()

    private fun rec(day: String, screenMin: Long, met: Boolean, baselineMin: Long = 240): StreakCalculator.SnapshotRecord {
        return StreakCalculator.SnapshotRecord(
            dayKey = day,
            totalScreenMs = screenMin * 60_000L,
            shortsReelsMs = 10 * 60_000L,
            baselineMs = baselineMin * 60_000L,
            limitMet = met
        )
    }

    @Test
    fun `calculates current streak longest streak and time saved`() {
        val keys = listOf("2026-05-05", "2026-05-06", "2026-05-07", "2026-05-08", "2026-05-09", "2026-05-10")
        val records = mapOf(
            "2026-05-05" to rec("2026-05-05", 180, true),
            "2026-05-06" to rec("2026-05-06", 190, true),
            "2026-05-07" to rec("2026-05-07", 200, true),
            "2026-05-08" to rec("2026-05-08", 300, false),
            "2026-05-09" to rec("2026-05-09", 150, true),
            "2026-05-10" to rec("2026-05-10", 140, true)
        )

        val summary = calc.calculate(keys, records, 240 * 60_000L, "2026-05-10")
        assertEquals(2, summary.currentStreak)
        assertEquals(3, summary.longestStreak)
        assertEquals(5, summary.daysMet)
        assertEquals(6, summary.daysTracked)
        assertEquals(100 * 60_000L, summary.timeSavedVsBaselineMs)
    }

    @Test
    fun `broken today resets current streak to zero`() {
        val keys = listOf("2026-05-08", "2026-05-09", "2026-05-10")
        val records = mapOf(
            "2026-05-08" to rec("2026-05-08", 120, true),
            "2026-05-09" to rec("2026-05-09", 130, true),
            "2026-05-10" to rec("2026-05-10", 350, false)
        )
        val summary = calc.calculate(keys, records, 240 * 60_000L, "2026-05-10")
        assertEquals(0, summary.currentStreak)
        assertEquals(2, summary.longestStreak)
        assertEquals(0L, summary.timeSavedVsBaselineMs)
    }
}
