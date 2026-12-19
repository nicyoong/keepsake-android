package com.keepsake.server.domain.automation

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationScheduleTest {
    private val zone = ZoneId.of("America/New_York")
    private fun iso(date: LocalDate, hour: Int, zone: ZoneId = this.zone) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `relative reminders honor user zone and report missed offsets`() {
        val now = iso(LocalDate.of(2026, 5, 1), 12, zone)
        val triggers = AutomationSchedule.reminderOffsets(LocalDate.of(2026, 6, 15), listOf(30, 7, 1), 9, zone.id, now)
        assertThat(triggers.map { it.offsetDays }).containsExactly(30, 7, 1)
        assertThat(triggers.first().atEpochMs).isEqualTo(iso(LocalDate.of(2026, 5, 16), 9))
        val missedAt = iso(LocalDate.of(2026, 6, 1), 12, zone)
        assertThat(AutomationSchedule.reminderOffsets(LocalDate.of(2026, 6, 15), listOf(30), 9, zone.id, missedAt)).isEmpty()
        assertThat(AutomationSchedule.reminderOffsets(LocalDate.of(2026, 6, 15), listOf(30), 9, zone.id, missedAt, includeMissed = true).single().missed).isTrue()
    }

    @Test
    fun `daylight saving gaps and monthly clamping stay deterministic`() {
        val calendar = AutomationSchedule.calendar(LocalDate.of(2026, 3, 8), 2, zone.id, 0)
        val local = Instant.ofEpochMilli(calendar.atEpochMs).atZone(zone)
        assertThat(local.toLocalDate()).isEqualTo(LocalDate.of(2026, 3, 8))
        assertThat(local.hour).isEqualTo(3)
        val monthly = AutomationSchedule.monthly(LocalDate.of(2026, 1, 31), 31, 9, ZoneId.of("UTC").id, 3, 0)
        assertThat(monthly.map { it.localDate }).containsExactly("2026-01-31", "2026-02-28", "2026-03-31")
        assertThat(AutomationSchedule.today(1_000L, "UTC")).isNotNull()
    }
}
