package com.keepsake.domain.timeline

import java.time.Instant
import java.time.ZoneId

/**
 * The only source of current time in the timeline subsystem. Tests supply a fixed clock,
 * so today, overdue and reminder boundaries are deterministic.
 */
interface TimelineClock {
    fun now(): Instant

    fun zone(): ZoneId
}

/** Follows the device clock and its current time zone. */
class SystemTimelineClock : TimelineClock {
    override fun now(): Instant = Instant.now()

    override fun zone(): ZoneId = ZoneId.systemDefault()
}

/** A clock that never moves, for tests and previews. */
class FixedTimelineClock(
    private val instant: Instant,
    private val zone: ZoneId,
) : TimelineClock {
    override fun now(): Instant = instant

    override fun zone(): ZoneId = zone
}
