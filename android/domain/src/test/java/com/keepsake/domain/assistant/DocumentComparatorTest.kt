package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentComparatorTest {
    private fun field(id: String, doc: String, name: String, value: String) = EvidenceItem(
        id = id, documentId = doc, documentVersion = 1, documentTitle = "Policy $doc", kind = EvidenceKind.FIELD,
        snippet = "Value $value", sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH,
        verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0, fieldName = name,
        value = value, normalizedValue = value,
    )

    @Test
    fun `comparison groups fields by document and reports differences`() {
        val result = DocumentComparator().compare(
            listOf(
                field("a", "a", "premium", "100.00"),
                field("b", "b", "premium", "120.00"),
                field("c", "a", "provider", "Acme"),
                field("d", "b", "provider", "Acme"),
            ),
        )
        assertTrue(result.complete)
        assertEquals(2, result.documents.size)
        assertEquals(listOf("premium"), result.differences.map { it.fieldName })
        assertTrue(result.rows.first { it.fieldName == "provider" }.agrees)
    }

    @Test
    fun `a single document is not a complete comparison`() {
        val result = DocumentComparator().compare(listOf(field("a", "a", "premium", "100.00")))
        assertFalse(result.complete)
        assertTrue(result.differences.isEmpty())
    }
}
