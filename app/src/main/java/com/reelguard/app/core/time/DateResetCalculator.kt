package com.reelguard.app.core.time

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Computes logical "discipline days" respecting a user-configured reset hour & minute
 * (for example, 04:00 AM so late-night usage counts toward the same day).
 */
class DateResetCalculator(
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun logicalDate(epochMs: Long, resetHour: Int, resetMinute: Int): LocalDate {
        val safeHour = resetHour.coerceIn(0, 23)
        val safeMinute = resetMinute.coerceIn(0, 59)
        val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zoneId)
        val resetTime = LocalTime.of(safeHour, safeMinute)
        return if (dateTime.toLocalTime().isBefore(resetTime)) {
            dateTime.toLocalDate().minusDays(1)
        } else {
            dateTime.toLocalDate()
        }
    }

    fun dayKey(epochMs: Long, resetHour: Int, resetMinute: Int): String {
        return logicalDate(epochMs, resetHour, resetMinute).format(formatter)
    }

    fun dayStartEpochMs(dayKey: String, resetHour: Int, resetMinute: Int): Long {
        val safeHour = resetHour.coerceIn(0, 23)
        val safeMinute = resetMinute.coerceIn(0, 59)
        val date = LocalDate.parse(dayKey, formatter)
        return date.atTime(safeHour, safeMinute).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun currentDayStartEpochMs(epochMs: Long, resetHour: Int, resetMinute: Int): Long {
        val key = dayKey(epochMs, resetHour, resetMinute)
        return dayStartEpochMs(key, resetHour, resetMinute)
    }

    fun nextResetEpochMs(epochMs: Long, resetHour: Int, resetMinute: Int): Long {
        val logical = logicalDate(epochMs, resetHour, resetMinute)
        val safeHour = resetHour.coerceIn(0, 23)
        val safeMinute = resetMinute.coerceIn(0, 59)
        return logical.plusDays(1).atTime(safeHour, safeMinute).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun isWeekend(epochMs: Long, resetHour: Int, resetMinute: Int): Boolean {
        val day = logicalDate(epochMs, resetHour, resetMinute).dayOfWeek
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
    }

    fun isWeekendDayKey(dayKey: String): Boolean {
        val day = LocalDate.parse(dayKey, formatter).dayOfWeek
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
    }

    fun recentDayKeys(epochMs: Long, resetHour: Int, resetMinute: Int, count: Int): List<String> {
        val today = logicalDate(epochMs, resetHour, resetMinute)
        return (count - 1 downTo 0).map { offset ->
            today.minusDays(offset.toLong()).format(formatter)
        }
    }

    fun formatDurationShort(ms: Long): String {
        val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            totalMinutes == 0L && ms >= 1_000L -> "${ms / 1_000L}s"
            else -> "${minutes}m"
        }
    }

    fun formatMinutesCompact(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }
}
