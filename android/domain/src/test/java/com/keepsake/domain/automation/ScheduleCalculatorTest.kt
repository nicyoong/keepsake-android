package com.keepsake.domain.automation

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleCalculatorTest {
    private val zone = ZoneId.of("America/New_York")
    private fun iso(date: LocalDate, hour: Int): Long = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `relative reminders honor the user timezone and skip or flag past offsets`() {
        val due = LocalDate.of(2026, 6, 15)
        val triggers = ScheduleCalculator.reminderOffsets(due, listOf(30, 7, 1), 9, zone.id, iso(LocalDate.of(2026, 5, 1), 12))
        assertEquals(listOf(30, 7, 1), triggers.map { it.offsetDays })
        assertEquals(iso(LocalDate.of(2026, 5, 16), 9), triggers.first().atEpochMs)
        assertFalse(triggers.first().missed)
        val late = iso(LocalDate.of(2026, 6, 1), 12)
        assertTrue(ScheduleCalculator.reminderOffsets(due, listOf(30), 9, zone.id, late).isEmpty())
        assertTrue(ScheduleCalculator.reminderOffsets(due, listOf(30), 9, zone.id, late, includeMissed = true).single().missed)
    }

    @Test
    fun `calendar and one time schedules handle daylight saving gaps and missed times`() {
        val trigger = ScheduleCalculator.plan(ScheduleSpec.CalendarDate("2026-03-08", hour = 2, timezone = zone.id), 0L).single()
        val local = Instant.ofEpochMilli(trigger.atEpochMs).atZone(zone)
        assertEquals(LocalDate.of(2026, 3, 8), local.toLocalDate())
        assertEquals(3, local.hour)
        val at = iso(LocalDate.of(2026, 1, 2), 9)
        assertTrue(ScheduleCalculator.plan(ScheduleSpec.OneTime(at), at + 1).isEmpty())
        assertTrue(ScheduleCalculator.plan(ScheduleSpec.OneTime(at), at + 1, includeMissed = true).single().missed)
    }

    @Test
    fun `monthly schedules clamp to the last day of shorter months`() {
        val triggers = ScheduleCalculator.plan(ScheduleSpec.Monthly("2026-01-31", 31, 9, zone.id, 3), 0L)
        assertEquals(listOf("2026-01-31", "2026-02-28", "2026-03-31"), triggers.map { it.localDate })
        assertFalse(triggers.first().idempotencyKey.isBlank())
    }
}
