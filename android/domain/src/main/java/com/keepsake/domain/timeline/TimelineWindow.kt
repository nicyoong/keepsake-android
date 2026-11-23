package com.keepsake.domain.timeline

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** A window a timeline query asks for. Past and overdue differ by completion state. */
enum class TimelineWindow { TODAY, TOMORROW, THIS_WEEK, THIS_MONTH, UPCOMING, PAST, OVERDUE, RANGE, ALL }

/** An inclusive local date range. A null bound is unbounded on that side. */
data class DateWindow(val from: LocalDate?, val toInclusive: LocalDate?) {
    fun contains(date: LocalDate): Boolean =
        (from == null || !date.isBefore(from)) && (toInclusive == null || !date.isAfter(toInclusive))
}

object TimelineWindows {
    /**
     * Resolves a window to local dates. Weeks start on Monday and months follow the
     * calendar, so a boundary is a calendar day, not a rolling number of hours.
     */
    fun resolve(
        window: TimelineWindow,
        today: LocalDate,
        from: LocalDate? = null,
        to: LocalDate? = null,
    ): DateWindow = when (window) {
        TimelineWindow.TODAY -> DateWindow(today, today)
        TimelineWindow.TOMORROW -> DateWindow(today.plusDays(1), today.plusDays(1))
        TimelineWindow.THIS_WEEK -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            DateWindow(monday, monday.plusDays(6))
        }
        TimelineWindow.THIS_MONTH -> DateWindow(
            today.withDayOfMonth(1),
            today.withDayOfMonth(today.lengthOfMonth()),
        )
        TimelineWindow.UPCOMING -> DateWindow(today, null)
        TimelineWindow.PAST, TimelineWindow.OVERDUE -> DateWindow(null, today.minusDays(1))
        TimelineWindow.RANGE -> {
            require(from != null) { "a custom range needs a start date" }
            require(to == null || !to.isBefore(from)) { "range end must not precede its start" }
            DateWindow(from, to ?: from)
        }
        TimelineWindow.ALL -> DateWindow(null, null)
    }
}

/** The local calendar day of the clock instant, the timeline's notion of today. */
object TimelineToday {
    fun resolve(clock: TimelineClock): LocalDate =
        clock.now().atZone(clock.zone()).toLocalDate()
}
