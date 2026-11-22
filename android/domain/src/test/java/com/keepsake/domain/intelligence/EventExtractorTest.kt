package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventExtractorTest {

    private fun field(name: String, value: String, confidence: Confidence = Confidence.HIGH) =
        ExtractedField(
            id = ExtractedField.idFor("d1", name, 1),
            documentId = "d1",
            name = name,
            label = FieldLabels[name] ?: name,
            sequence = 1,
            value = value,
            normalizedValue = value,
            confidence = confidence,
            method = ExtractionMethod.PATTERN,
            evidence = Evidence(1, "d1:c0", 0, 10, "due date line"),
        )

    @Test
    fun `invoice dates become date-only events`() {
        val events = EventExtractor.extract(
            "d1",
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.ISSUE_DATE, "2026-01-12"), field(FieldNames.DUE_DATE, "2026-02-11")),
        )
        assertEquals(listOf(EventType.INVOICE_ISSUE, EventType.PAYMENT_DUE), events.map { it.type })
        assertEquals(LocalDate.of(2026, 2, 11), events.last().date)
        assertTrue(events.all { it.startAt == null && it.evidence != null })
    }

    @Test
    fun `low confidence is carried into the event`() {
        val event = EventExtractor.extract(
            "d1",
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.DUE_DATE, "2026-02-11", Confidence.LOW)),
        ).single()
        assertEquals(Confidence.LOW, event.confidence)
        assertEquals(ReviewStatus.MACHINE, event.status)
        assertNull(event.startAt)
    }
}
