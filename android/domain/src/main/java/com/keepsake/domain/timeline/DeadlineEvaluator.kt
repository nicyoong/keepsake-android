package com.keepsake.domain.timeline

import java.time.temporal.ChronoUnit

/** Where an event sits relative to today, from the user's point of view. */
enum class DeadlineState {
    COMPLETED,
    DISMISSED,
    NOT_A_DEADLINE,
    UNDATED,
    OVERDUE,
    TODAY,
    DUE_SOON,
    SCHEDULED,
}

/**
 * Evaluates deadlines against the injected clock and zone, so an overdue item is decided
 * by the user's local calendar day rather than a UTC instant.
 */
class DeadlineEvaluator(
    private val clock: TimelineClock,
    private val soonDays: Int = DEFAULT_SOON_DAYS,
) {
    fun state(event: TimelineEvent): DeadlineState {
        if (event.isCompleted) return DeadlineState.COMPLETED
        if (event.isDismissed) return DeadlineState.DISMISSED
        if (!event.category.deadline) return DeadlineState.NOT_A_DEADLINE
        val date = event.dateIn(clock.zone()) ?: return DeadlineState.UNDATED
        val today = TimelineToday.resolve(clock)
        return when {
            date.isBefore(today) -> DeadlineState.OVERDUE
            date == today -> DeadlineState.TODAY
            ChronoUnit.DAYS.between(today, date) <= soonDays -> DeadlineState.DUE_SOON
            else -> DeadlineState.SCHEDULED
        }
    }

    fun daysUntil(event: TimelineEvent): Long? {
        val date = event.dateIn(clock.zone()) ?: return null
        return ChronoUnit.DAYS.between(TimelineToday.resolve(clock), date)
    }

    /** Overdue and due soon deadlines, most urgent first. */
    fun attention(events: List<TimelineEvent>): List<TimelineEvent> = events
        .filter { state(it) in ATTENTION_STATES }
        .sortedWith(compareBy({ it.dateIn(clock.zone()) }, { it.title }))

    /** The next deadline the user still has to act on. */
    fun next(events: List<TimelineEvent>): TimelineEvent? = events
        .filter { it.isOpenDeadline && state(it) != DeadlineState.UNDATED }
        .filter { state(it) != DeadlineState.OVERDUE }
        .minWithOrNull(compareBy({ it.dateIn(clock.zone()) }, { it.title }))

    companion object {
        const val DEFAULT_SOON_DAYS = 30
        val ATTENTION_STATES = setOf(DeadlineState.OVERDUE, DeadlineState.TODAY, DeadlineState.DUE_SOON)
    }
}
