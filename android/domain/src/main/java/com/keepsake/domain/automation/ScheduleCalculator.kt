package com.keepsake.domain.automation

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/** Durable schedule planning with explicit user zone, civil dates and DST handling. */
object ScheduleCalculator {

    fun plan(spec: ScheduleSpec, nowEpochMs: Long, includeMissed: Boolean = false): List<PlannedTrigger> =
        when (spec) {
            is ScheduleSpec.OneTime -> listOf(
                PlannedTrigger("once:${spec.atEpochMs}", spec.atEpochMs, Instant.ofEpochMilli(spec.atEpochMs).atZone(ZoneId.of("UTC")).toLocalDate().toString(), missed = spec.atEpochMs < nowEpochMs),
            )
            is ScheduleSpec.RelativeToDueDate -> reminderOffsets(LocalDate.parse(spec.dueDate), listOf(spec.offsetDays), spec.hour, spec.timezone, nowEpochMs, includeMissed)
            is ScheduleSpec.CalendarDate -> {
                val at = instantOf(LocalDate.parse(spec.date), spec.hour, spec.timezone)
                listOf(PlannedTrigger("cal:${spec.date}:${spec.hour}:${spec.timezone}", at, spec.date, missed = at < nowEpochMs))
            }
            is ScheduleSpec.Monthly -> monthly(spec, nowEpochMs)
        }.filter { includeMissed || !it.missed }

    fun reminderOffsets(dueDate: LocalDate, offsets: List<Int>, hour: Int, timezone: String, nowEpochMs: Long, includeMissed: Boolean = false): List<PlannedTrigger> {
        require(hour in 0..23) { "hour must be between 0 and 23" }
        val zone = ZoneId.of(timezone)
        return offsets.distinct().sortedDescending().map { offset ->
            val date = dueDate.minusDays(offset.toLong())
            val at = instantOf(date, hour, timezone)
            PlannedTrigger("reminder:$dueDate:$offset:$hour:${zone.id}", at, date.toString(), offset, at < nowEpochMs)
        }.sortedBy { it.atEpochMs }.filter { includeMissed || !it.missed }
    }

    private fun monthly(spec: ScheduleSpec.Monthly, nowEpochMs: Long): List<PlannedTrigger> {
        require(spec.dayOfMonth in 1..31) { "day of month must be between 1 and 31" }
        require(spec.count in 1..60) { "monthly count must be between 1 and 60" }
        val zone = ZoneId.of(spec.timezone)
        val start = YearMonth.from(LocalDate.parse(spec.startDate))
        return (0 until spec.count).map { index ->
            val month = start.plusMonths(index.toLong())
            val date = month.atDay(spec.dayOfMonth.coerceAtMost(month.lengthOfMonth()))
            val at = instantOf(date, spec.hour, spec.timezone)
            PlannedTrigger("monthly:$date:${spec.dayOfMonth}:${spec.hour}:${zone.id}", at, date.toString(), missed = at < nowEpochMs)
        }.filter { !it.missed }
    }

    private fun instantOf(date: LocalDate, hour: Int, timezone: String): Long =
        ZonedDateTime.of(date, LocalTime.of(hour, 0), ZoneId.of(timezone)).toInstant().toEpochMilli()
}
