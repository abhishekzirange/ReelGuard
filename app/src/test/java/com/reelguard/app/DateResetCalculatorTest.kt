package com.reelguard.app

import com.reelguard.app.core.time.DateResetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class DateResetCalculatorTest {

    private val calc = DateResetCalculator(ZoneOffset.UTC)

    private fun utcMs(year: Int, month: Int, day: Int, hour: Int, min: Int): Long {
        return LocalDateTime.of(year, month, day, hour, min).toInstant(ZoneOffset.UTC).toEpochMilli()
    }

    @Test
    fun `midnight reset keeps same day key`() {
        val t1 = utcMs(2026, 5, 10, 0, 1)
        val t2 = utcMs(2026, 5, 10, 23, 59)
        assertEquals("2026-05-10", calc.dayKey(t1, 0, 0))
        assertEquals("2026-05-10", calc.dayKey(t2, 0, 0))
    }

    @Test
    fun `custom 4am reset counts late night usage toward previous logical day`() {
        val beforeReset = utcMs(2026, 5, 10, 3, 59)
        val atReset = utcMs(2026, 5, 10, 4, 0)
        assertEquals("2026-05-09", calc.dayKey(beforeReset, 4, 0))
        assertEquals("2026-05-10", calc.dayKey(atReset, 4, 0))
    }

    @Test
    fun `weekend detection uses logical day`() {
        // 2026-05-09 is Saturday; 2026-05-10 is Sunday; 2026-05-11 is Monday
        assertTrue(calc.isWeekend(utcMs(2026, 5, 9, 12, 0), 0, 0))
        assertTrue(calc.isWeekend(utcMs(2026, 5, 10, 2, 0), 4, 0)) // still Saturday logical day
        assertFalse(calc.isWeekend(utcMs(2026, 5, 11, 8, 0), 0, 0))
    }

    @Test
    fun `next reset timestamp matches configured hour`() {
        val now = utcMs(2026, 5, 10, 22, 0)
        val nextReset = calc.nextResetEpochMs(now, 4, 0)
        assertEquals(utcMs(2026, 5, 11, 4, 0), nextReset)
    }

    @Test
    fun `recentDayKeys returns chronological sequence ending today`() {
        val now = utcMs(2026, 5, 10, 14, 0)
        val keys = calc.recentDayKeys(now, 0, 0, 3)
        assertEquals(listOf("2026-05-08", "2026-05-09", "2026-05-10"), keys)
    }

    @Test
    fun `duration formatting is compact and readable`() {
        assertEquals("3h 12m", calc.formatDurationShort((3 * 60 + 12) * 60_000L))
        assertEquals("42m", calc.formatDurationShort(42 * 60_000L))
        assertEquals("4h", calc.formatMinutesCompact(240))
        assertEquals("35m", calc.formatMinutesCompact(35))
    }
}
