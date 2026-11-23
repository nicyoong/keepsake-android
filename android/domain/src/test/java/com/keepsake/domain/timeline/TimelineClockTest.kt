package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineClockTest {

    @Test
    fun `a fixed clock reports its instant and zone`() {
        val clock = FixedTimelineClock(
            Instant.parse("2026-04-01T08:00:00Z"),
            ZoneId.of("Europe/Berlin"),
        )

        assertEquals(Instant.parse("2026-04-01T08:00:00Z"), clock.now())
        assertEquals(ZoneId.of("Europe/Berlin"), clock.zone())
    }

    @Test
    fun `today is derived from the clock instant in the clock zone`() {
        val clock = FixedTimelineClock(
            Instant.parse("2026-04-01T23:30:00Z"),
            ZoneId.of("Europe/Berlin"),
        )

        assertEquals(LocalDate.of(2026, 4, 2), TimelineToday.resolve(clock))
    }
}
