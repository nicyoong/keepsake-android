package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.ReviewStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEventTest {
    private val zone = ZoneId.of("Europe/Berlin")

    private fun event(
        category: EventCategory = EventCategory.PAYMENT_DUE,
        confidence: Confidence = Confidence.HIGH,
        verification: ReviewStatus = ReviewStatus.MACHINE,
        completedAt: Long? = null,
        dismissedAt: Long? = null,
        sources: List<EventSource> = listOf(EventSource("doc1"), EventSource("doc2")),
    ) = TimelineEvent(
        id = "event1",
        title = "Invoice payment",
        description = null,
        category = category,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 1)),
        sources = sources,
        confidence = confidence,
        verification = verification,
        completedAt = completedAt,
        dismissedAt = dismissedAt,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `sources are distinct and expose a primary document`() {
        val event = event()

        assertEquals(listOf("doc1", "doc2"), event.documentIds)
        assertEquals("doc1", event.primarySource?.documentId)
    }

    @Test
    fun `an open deadline excludes completed and dismissed rows`() {
        assertTrue(event().isOpenDeadline)
        assertFalse(event(completedAt = 5L).isOpenDeadline)
        assertFalse(event(dismissedAt = 5L).isOpenDeadline)
        assertFalse(event(category = EventCategory.INVOICE_ISSUED).isOpenDeadline)
    }

    @Test
    fun `a low confidence machine value needs review but a user decision clears it`() {
        assertTrue(event(confidence = Confidence.LOW).needsReview)
        assertTrue(event(confidence = Confidence.UNVERIFIED).needsReview)
        assertFalse(event(confidence = Confidence.LOW, verification = ReviewStatus.CONFIRMED).needsReview)
        assertFalse(event(confidence = Confidence.HIGH).needsReview)
    }

    @Test
    fun `a timestamp event uses its own date in the viewer zone`() {
        val event = event().copy(
            timing = EventTiming.Timed(
                Instant.parse("2026-04-01T22:30:00Z"),
                zone = ZoneId.of("America/New_York"),
            ),
        )

        assertEquals(LocalDate.of(2026, 4, 1), event.dateIn(zone))
    }

    @Test
    fun `a blank title and out of range lead days are rejected`() {
        assertTrue(runCatching { event().copy(title = " ") }.isFailure)
        assertTrue(runCatching { event().copy(reminderLeadDays = setOf(400)) }.isFailure)
    }
}
