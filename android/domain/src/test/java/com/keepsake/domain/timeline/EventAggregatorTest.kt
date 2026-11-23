package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.ReviewStatus
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventAggregatorTest {
    private val zone = ZoneId.of("Europe/Berlin")

    private fun event(
        id: String,
        documentId: String? = null,
        date: LocalDate = LocalDate.of(2026, 4, 1),
        title: String = "Policy renewal",
        category: EventCategory = EventCategory.POLICY_RENEWAL,
        verification: ReviewStatus = ReviewStatus.MACHINE,
        confidence: Confidence = Confidence.MEDIUM,
        description: String? = null,
    ) = TimelineEvent(
        id = id,
        title = title,
        description = description,
        category = category,
        timing = EventTiming.DateOnly(date),
        sources = listOfNotNull(documentId?.let { EventSource(it) }),
        confidence = confidence,
        verification = verification,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun `two documents describing one event become one event with two sources`() {
        val merged = EventAggregator.aggregate(
            listOf(event("a", "doc1"), event("b", "doc2", confidence = Confidence.HIGH)),
            zone,
        )

        assertEquals(1, merged.size)
        assertEquals(listOf("doc1", "doc2"), merged.single().documentIds)
        assertEquals(Confidence.HIGH, merged.single().confidence)
    }

    @Test
    fun `events sharing a date but not a title or category stay separate`() {
        val merged = EventAggregator.aggregate(
            listOf(
                event("a", title = "Policy renewal"),
                event("b", title = "Payment due", category = EventCategory.PAYMENT_DUE),
                event("c", title = "Car insurance renewal"),
            ),
            zone,
        )

        assertEquals(3, merged.size)
    }

    @Test
    fun `a conflicting date is preserved as a separate event`() {
        val merged = EventAggregator.aggregate(
            listOf(event("a", date = LocalDate.of(2026, 4, 1)), event("b", date = LocalDate.of(2026, 5, 1))),
            zone,
        )

        assertEquals(2, merged.size)
    }

    @Test
    fun `a user edited event wins over the machine row`() {
        val merged = EventAggregator.aggregate(
            listOf(
                event("a", "doc1", verification = ReviewStatus.MACHINE),
                event("b", "doc2", verification = ReviewStatus.EDITED, title = "Policy renewal "),
            ),
            zone,
        )

        assertEquals("b", merged.single().id)
        assertEquals(ReviewStatus.EDITED, merged.single().verification)
        assertEquals(2, merged.single().sources.size)
    }

    @Test
    fun `titles are normalized for matching but the preferred title is kept`() {
        val merged = EventAggregator.aggregate(
            listOf(event("a", title = "Policy  Renewal."), event("b", title = "policy renewal")),
            zone,
        )

        assertEquals(1, merged.size)
        assertEquals("Policy  Renewal.", merged.single().title)
    }

    @Test
    fun `a rejection hides the merged event`() {
        val merged = EventAggregator.aggregate(
            listOf(event("a", "doc1"), event("b", "doc2", verification = ReviewStatus.REJECTED)),
            zone,
        )

        assertEquals(ReviewStatus.REJECTED, merged.single().verification)
        assertEquals(2, merged.single().sources.size)
    }
}
