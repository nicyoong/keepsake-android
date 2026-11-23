package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventTimingTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `a date only value stays a local date in every zone`() {
        val timing = EventTiming.DateOnly(LocalDate.of(2026, 3, 1))

        assertTrue(timing.allDay)
        assertEquals(LocalDate.of(2026, 3, 1), timing.dateIn(berlin))
        assertEquals(LocalDate.of(2026, 3, 1), timing.dateIn(ZoneId.of("Pacific/Auckland")))
    }

    @Test
    fun `a date only start resolves in the viewer zone`() {
        val timing = EventTiming.DateOnly(LocalDate.of(2026, 3, 1))

        assertEquals(
            ZonedDateTime.of(2026, 3, 1, 0, 0, 0, 0, berlin).toInstant(),
            timing.startInstant(berlin),
        )
    }

    @Test
    fun `a timed value keeps its own zone`() {
        val start = Instant.parse("2026-03-01T23:30:00Z")
        val timing = EventTiming.Timed(start, zone = ZoneId.of("America/New_York"))

        assertFalse(timing.allDay)
        assertEquals(LocalDate.of(2026, 3, 1), timing.dateIn(ZoneId.of("Pacific/Auckland")))
        assertEquals(LocalDate.of(2026, 3, 1), timing.dateIn(ZoneId.of("America/New_York")))
    }

    @Test
    fun `a timed value without a zone is read in the viewer zone`() {
        val timing = EventTiming.Timed(Instant.parse("2026-03-01T23:30:00Z"))

        assertEquals(LocalDate.of(2026, 3, 2), timing.dateIn(berlin))
    }

    @Test
    fun `an end before the start is rejected`() {
        val failed = runCatching {
            EventTiming.Timed(Instant.parse("2026-03-01T10:00:00Z"), Instant.parse("2026-03-01T09:00:00Z"))
        }.isFailure

        assertTrue(failed)
    }

    @Test
    fun `an uncertain timing may carry no date`() {
        val timing = EventTiming.Uncertain(null, "Spring 2026")

        assertNull(timing.dateIn(berlin))
        assertEquals("Spring 2026", timing.note)
    }
}
