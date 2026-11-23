package com.keepsake.domain.timeline

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineWindowTest {
    private val today = LocalDate.of(2026, 4, 1)

    @Test
    fun `today and tomorrow are single days`() {
        assertEquals(
            DateWindow(today, today),
            TimelineWindows.resolve(TimelineWindow.TODAY, today),
        )
        assertEquals(
            DateWindow(today.plusDays(1), today.plusDays(1)),
            TimelineWindows.resolve(TimelineWindow.TOMORROW, today),
        )
    }

    @Test
    fun `a week runs from Monday to Sunday`() {
        val week = TimelineWindows.resolve(TimelineWindow.THIS_WEEK, today)

        assertEquals(LocalDate.of(2026, 3, 30), week.from)
        assertEquals(LocalDate.of(2026, 4, 5), week.toInclusive)
    }

    @Test
    fun `a month covers its first and last day`() {
        val month = TimelineWindows.resolve(TimelineWindow.THIS_MONTH, today)

        assertEquals(LocalDate.of(2026, 4, 1), month.from)
        assertEquals(LocalDate.of(2026, 4, 30), month.toInclusive)
        assertFalse(month.contains(LocalDate.of(2026, 5, 1)))
    }

    @Test
    fun `past and overdue end before today`() {
        val past = TimelineWindows.resolve(TimelineWindow.PAST, today)

        assertEquals(today.minusDays(1), past.toInclusive)
        assertEquals(null, past.from)
        assertFalse(past.contains(today))
    }

    @Test
    fun `upcoming is open ended and all is unbounded`() {
        assertEquals(DateWindow(today, null), TimelineWindows.resolve(TimelineWindow.UPCOMING, today))
        assertEquals(DateWindow(null, null), TimelineWindows.resolve(TimelineWindow.ALL, today))
    }

    @Test
    fun `a custom range keeps its bounds and rejects an inverted range`() {
        val range = TimelineWindows.resolve(
            TimelineWindow.RANGE,
            today,
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 9),
        )

        assertTrue(range.contains(LocalDate.of(2026, 1, 9)))
        assertFalse(range.contains(LocalDate.of(2026, 1, 10)))
        assertTrue(
            runCatching {
                TimelineWindows.resolve(TimelineWindow.RANGE, today, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1))
            }.isFailure,
        )
    }
}
