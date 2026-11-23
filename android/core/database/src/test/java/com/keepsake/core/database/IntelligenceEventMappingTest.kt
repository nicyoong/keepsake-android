package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.ExtractedEvent
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class IntelligenceEventMappingTest {
    private val event = ExtractedEvent(
        id = "d1:event:payment_due:2026-01-31",
        type = EventType.PAYMENT_DUE,
        date = LocalDate.of(2026, 1, 31),
        title = "Payment due",
        confidence = Confidence.MEDIUM,
        evidence = Evidence(1, "d1:c0", 4, 20, "Due 31 January 2026"),
    )

    @Test
    fun `an event keeps its date type and evidence`() {
        val stored = event.toEntity("d1", DocumentCategory.INVOICE, 2, 5_000L).toDomain()

        assertEquals(EventType.PAYMENT_DUE, stored.type)
        assertEquals(LocalDate.of(2026, 1, 31), stored.date)
        assertEquals(null, stored.startAt)
        assertEquals(Confidence.MEDIUM, stored.confidence)
        assertEquals("Due 31 January 2026", stored.evidence?.quote)
        assertEquals("d1", event.toEntity("d1", DocumentCategory.INVOICE, 2, 5_000L).documentId)
        assertEquals("PAYMENT_DUE", event.toEntity("d1", DocumentCategory.INVOICE, 2, 5_000L).category)
    }
}
