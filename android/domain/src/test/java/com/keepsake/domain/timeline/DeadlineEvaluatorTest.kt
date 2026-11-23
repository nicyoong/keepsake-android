package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeadlineEvaluatorTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val clock = FixedTimelineClock(Instant.parse("2026-04-01T10:00:00Z"), zone)
    private val evaluator = DeadlineEvaluator(clock)

    private fun event(
        date: LocalDate,
        category: EventCategory = EventCategory.PAYMENT_DUE,
        completedAt: Long? = null,
    ) = TimelineEvent(
        id = "e-$date",
        title = "Payment $date",
        description = null,
        category = category,
        timing = EventTiming.DateOnly(date),
        completedAt = completedAt,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `today, overdue and soon use the clock local day`() {
        assertEquals(DeadlineState.TODAY, evaluator.state(event(LocalDate.of(2026, 4, 1))))
        assertEquals(DeadlineState.OVERDUE, evaluator.state(event(LocalDate.of(2026, 3, 31))))
        assertEquals(DeadlineState.DUE_SOON, evaluator.state(event(LocalDate.of(2026, 4, 20))))
        assertEquals(DeadlineState.SCHEDULED, evaluator.state(event(LocalDate.of(2026, 6, 1))))
    }

    @Test
    fun `a completed deadline is not overdue`() {
        assertEquals(
            DeadlineState.COMPLETED,
            evaluator.state(event(LocalDate.of(2026, 3, 1), completedAt = 5L)),
        )
    }

    @Test
    fun `an issued document is not a deadline`() {
        assertEquals(
            DeadlineState.NOT_A_DEADLINE,
            evaluator.state(event(LocalDate.of(2026, 3, 1), category = EventCategory.DOCUMENT_ISSUED)),
        )
    }

    @Test
    fun `days until counts calendar days`() {
        assertEquals(9L, evaluator.daysUntil(event(LocalDate.of(2026, 4, 10))))
        assertEquals(-2L, evaluator.daysUntil(event(LocalDate.of(2026, 3, 30))))
        assertNull(
            evaluator.daysUntil(event(LocalDate.of(2026, 4, 10)).copy(timing = EventTiming.Uncertain(null))),
        )
    }

    @Test
    fun `attention lists overdue then soon, and next skips overdue`() {
        val overdue = event(LocalDate.of(2026, 3, 20))
        val soon = event(LocalDate.of(2026, 4, 9))
        val later = event(LocalDate.of(2026, 8, 1))

        assertEquals(listOf(overdue, soon), evaluator.attention(listOf(later, soon, overdue)))
        assertEquals(soon, evaluator.next(listOf(overdue, soon, later)))
    }
}
