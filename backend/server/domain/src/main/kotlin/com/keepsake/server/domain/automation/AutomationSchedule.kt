package com.keepsake.server.domain.automation

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class PlannedTrigger(
    val idempotencyKey: String, val atEpochMs: Long, val localDate: String,
    val offsetDays: Int? = null, val missed: Boolean = false,
)

/** Deterministic relative date planning in the user zone, independent of server time. */
object AutomationSchedule {

    fun reminderOffsets(
        dueDate: LocalDate, offsets: List<Int>, hour: Int, timezone: String,
        nowMs: Long, includeMissed: Boolean = false,
    ): List<PlannedTrigger> {
        require(hour in 0..23) { "hour must be between 0 and 23" }
        val zone = ZoneId.of(timezone)
        return offsets.distinct().sortedDescending().map { offset ->
            val date = dueDate.minusDays(offset.toLong())
            val at = at(date, hour, timezone)
            PlannedTrigger("reminder:$dueDate:$offset:$hour:${zone.id}", at, date.toString(), offset, at < nowMs)
        }.sortedBy { it.atEpochMs }.filter { includeMissed || !it.missed }
    }

    fun calendar(date: LocalDate, hour: Int, timezone: String, nowMs: Long): PlannedTrigger {
        val at = at(date, hour, timezone)
        return PlannedTrigger("calendar:$date:$hour:$timezone", at, date.toString(), missed = at < nowMs)
    }

    fun monthly(start: LocalDate, dayOfMonth: Int, hour: Int, timezone: String, count: Int, nowMs: Long): List<PlannedTrigger> {
        require(dayOfMonth in 1..31 && count in 1..60) { "monthly schedule is invalid" }
        val zone = ZoneId.of(timezone)
        return (0 until count).map { index ->
            val month = java.time.YearMonth.from(start).plusMonths(index.toLong())
            val date = month.atDay(dayOfMonth.coerceAtMost(month.lengthOfMonth()))
            val at = at(date, hour, timezone)
            PlannedTrigger("monthly:$date:$dayOfMonth:$hour:${zone.id}", at, date.toString(), missed = at < nowMs)
        }.filter { !it.missed }
    }

    private fun at(date: LocalDate, hour: Int, timezone: String): Long =
        ZonedDateTime.of(date, LocalTime.of(hour, 0), ZoneId.of(timezone)).toInstant().toEpochMilli()

    fun today(nowMs: Long, timezone: String): LocalDate =
        Instant.ofEpochMilli(nowMs).atZone(ZoneId.of(timezone)).toLocalDate()
}
