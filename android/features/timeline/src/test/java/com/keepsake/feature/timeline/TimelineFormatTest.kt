package com.keepsake.feature.timeline

import com.keepsake.domain.timeline.DeadlineState
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEvent
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineFormatTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 4, 1)

    @Test
    fun `relative day headers name today and tomorrow`() {
        assertEquals("Today", TimelineFormat.dayHeader(today, today))
        assertEquals("Tomorrow", TimelineFormat.dayHeader(today.plusDays(1), today))
        assertEquals("Yesterday", TimelineFormat.dayHeader(today.minusDays(1), today))
        assertTrue(TimelineFormat.dayHeader(LocalDate.of(2026, 4, 10), today).contains("10"))
    }

    @Test
    fun `the month grid covers six full weeks`() {
        val grid = TimelineFormat.monthGrid(YearMonth.of(2026, 4))

        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2026, 3, 30), grid.first())
        assertTrue(grid.contains(LocalDate.of(2026, 4, 30)))
    }

    @Test
    fun `a date only event reads as all day`() {
        val event = TimelineEvent(
            id = "e1",
            title = "Rent",
            description = null,
            category = com.keepsake.domain.timeline.EventCategory.PAYMENT_DUE,
            timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 1)),
            createdAt = 1L,
            updatedAt = 1L,
        )

        assertEquals("All day", TimelineFormat.time(event, zone))
    }

    @Test
    fun `deadline labels say how late or how soon`() {
        assertEquals("Due today", TimelineFormat.deadlineLabel(DeadlineState.TODAY, 0))
        assertEquals("Due tomorrow", TimelineFormat.deadlineLabel(DeadlineState.DUE_SOON, 1))
        assertEquals("Due in 7 days", TimelineFormat.deadlineLabel(DeadlineState.DUE_SOON, 7))
        assertEquals("Overdue by 2 days", TimelineFormat.deadlineLabel(DeadlineState.OVERDUE, -2))
        assertEquals(null, TimelineFormat.deadlineLabel(DeadlineState.SCHEDULED, 40))
    }
}
