package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * When an event happens. A date only value is never converted to a UTC instant: it stays
 * a calendar day until a viewer zone is supplied. A timed value keeps its own zone when
 * the source stated one, and an uncertain value keeps whatever the extractor could read.
 */
sealed interface EventTiming {
    data class DateOnly(val date: LocalDate) : EventTiming

    data class Timed(
        val start: Instant,
        val end: Instant? = null,
        val zone: ZoneId? = null,
    ) : EventTiming {
        init {
            require(end == null || !end.isBefore(start)) { "end must not precede start" }
        }
    }

    data class Uncertain(val date: LocalDate?, val note: String? = null) : EventTiming

    /** True when the source states a calendar day without a time of day. */
    val allDay: Boolean
        get() = this is DateOnly

    /** The instant this event starts, evaluated in [zone] when it has no instant. */
    fun startInstant(zone: ZoneId): Instant? = when (this) {
        is DateOnly -> date.atStartOfDay(zone).toInstant()
        is Timed -> start
        is Uncertain -> date?.atStartOfDay(zone)?.toInstant()
    }

    /** The calendar day a viewer in [zone] sees, using the event zone when it has one. */
    fun dateIn(zone: ZoneId): LocalDate? = when (this) {
        is DateOnly -> date
        is Timed -> start.atZone(this.zone ?: zone).toLocalDate()
        is Uncertain -> date
    }
}
