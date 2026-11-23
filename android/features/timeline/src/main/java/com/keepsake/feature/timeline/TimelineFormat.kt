package com.keepsake.feature.timeline

import com.keepsake.domain.timeline.DeadlineState
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEvent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Display strings for the timeline. Formatting lives here so the UI stays simple. */
object TimelineFormat {
    fun dayHeader(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()))
    }

    fun monthLabel(month: YearMonth): String = month.format(
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()),
    )

    fun time(event: TimelineEvent, zone: ZoneId): String = when (val timing = event.timing) {
        is EventTiming.DateOnly -> "All day"
        is EventTiming.Timed -> LocalTime.ofInstant(timing.start, timing.zone ?: zone).let {
            it.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        }
        is EventTiming.Uncertain -> "Date uncertain"
    }

    fun dateLabel(event: TimelineEvent, zone: ZoneId): String =
        event.dateIn(zone)?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            ?: "No date"

    fun deadlineLabel(state: DeadlineState, days: Long?): String? = when (state) {
        DeadlineState.OVERDUE -> when (days) {
            null -> "Overdue"
            -1L -> "Overdue by 1 day"
            else -> "Overdue by ${-days} days"
        }
        DeadlineState.TODAY -> "Due today"
        DeadlineState.DUE_SOON -> when (days) {
            1L -> "Due tomorrow"
            else -> "Due in $days days"
        }
        else -> null
    }

    fun weekdayInitial(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.NARROW, Locale.getDefault())

    /** Every day cell of the month grid, including leading days from the previous month. */
    fun monthGrid(month: YearMonth): List<LocalDate> {
        val first = month.atDay(1)
        val leading = (first.dayOfWeek.value + 6) % 7
        return (0 until leading).map { first.minusDays((leading - it).toLong()) } +
            (1..month.lengthOfMonth()).map { month.atDay(it) } +
            (1..42 - leading - month.lengthOfMonth()).map { month.atEndOfMonth().plusDays(it.toLong()) }
    }
}
