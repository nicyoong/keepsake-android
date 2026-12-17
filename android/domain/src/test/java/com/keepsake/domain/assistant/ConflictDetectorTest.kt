package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConflictDetectorTest {
    private fun field(id: String, doc: String, name: String, value: String, currency: String? = null, date: LocalDate? = null) =
        EvidenceItem(
            id = id, documentId = doc, documentVersion = 1, documentTitle = "Policy $doc", kind = EvidenceKind.FIELD,
            snippet = "Value $value", sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH,
            verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0, fieldName = name,
            value = value, currency = currency, date = date)
    @Test
    fun `conflicting dates and amounts are reported and safe pairs are ignored`() {
        val conflicts = ConflictDetector().detect(listOf(
            field("a", "a", "expiration_date", "2026-06-30", date = LocalDate.of(2026, 6, 30)),
            field("b", "b", "expiration_date", "2026-07-31", date = LocalDate.of(2026, 7, 31)),
            field("c", "a", "total_amount", "100.00", "MYR"),
            field("d", "b", "total_amount", "120.00", "MYR"),
            field("e", "c", "total_amount", "100.00", "USD"),
            field("f", "d", "total_amount", "100.00", "MYR"),
        ))
        assertEquals(setOf("expiration_date", "total_amount"), conflicts.map { it.fieldName }.toSet())
        val expiry = conflicts.first { it.fieldName == "expiration_date" }
        assertEquals("a", expiry.left.documentId)
        assertTrue(expiry.explanation.contains("neither value is preferred"))
        assertEquals(3, conflicts.size)
    }
}
