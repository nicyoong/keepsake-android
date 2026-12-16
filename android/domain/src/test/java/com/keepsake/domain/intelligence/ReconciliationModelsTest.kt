package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class ReconciliationModelsTest {

    private fun field(name: String, value: String, currency: String? = null) = ExtractedField(
        id = ExtractedField.idFor("d1", name, 1),
        documentId = "d1",
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = 1,
        value = value,
        normalizedValue = value,
        currency = currency,
        confidence = Confidence.HIGH,
        method = ExtractionMethod.RULE,
        evidence = Evidence(2, "c1", 4, 9, "Total"),
    )

    @Test
    fun `a reference keeps the value currency and evidence`() {
        val reference = FieldReference.of(field(FieldNames.TOTAL, "10.00", "EUR"))
        assertEquals("d1", reference.documentId)
        assertEquals("10.00", reference.value)
        assertEquals("EUR", reference.currency)
        assertEquals(2, reference.evidence?.pageNumber)
        assertEquals("c1", reference.evidence?.chunkId)
    }

    @Test
    fun `a finding id is stable for the same document pair and field`() {
        val left = FieldReference.of(field(FieldNames.TOTAL, "10.00"))
        val right = left.copy(documentId = "d2")
        val finding = ReconciliationFinding(
            ReconciliationKind.CONFLICTING_AMOUNT,
            IssueSeverity.REVIEW,
            FieldNames.TOTAL,
            "Amounts differ",
            left,
            right,
        )
        assertEquals(finding.id, finding.copy(message = "Other text").id)
        assertEquals("d1|d2|total_amount|CONFLICTING_AMOUNT", finding.id)
    }
}
