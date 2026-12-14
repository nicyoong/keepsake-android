package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileDocumentsTest {

    private val base = ExtractedField(
        id = "f", documentId = "a", name = "", label = "", sequence = 1,
        value = "", normalizedValue = "", currency = "EUR", confidence = Confidence.HIGH,
        method = ExtractionMethod.RULE, evidence = Evidence(1, "c1", 0, 1, "x"),
    )

    private fun field(name: String, value: String, status: ReviewStatus = ReviewStatus.MACHINE) =
        base.copy(
            id = ExtractedField.idFor("a", name, 1), name = name, value = value,
            normalizedValue = value, label = FieldLabels[name] ?: name, status = status,
            evidence = Evidence(1, "c1", 0, value.length, value),
        )

    private fun document(id: String, vararg fields: ExtractedField) = DocumentIntelligence(
        id, DocumentCategory.INVOICE, Confidence.HIGH, ExtractionMethod.RULE,
        fields = fields.map { it.copy(documentId = id) }, extractorVersion = "test",
        extractionVersion = 1, updatedAt = 0,
    )

    @Test
    fun `a shared invoice number is reported without choosing a value`() {
        val finding = ReconcileDocuments()(
            document("a", field(FieldNames.INVOICE_NUMBER, "INV-7")),
            document("b", field(FieldNames.INVOICE_NUMBER, "inv 7")),
        ).single()
        assertEquals(ReconciliationKind.SHARED_IDENTIFIER, finding.kind)
        assertEquals(IssueSeverity.INFO, finding.severity)
        assertEquals("a", finding.left.documentId)
        assertEquals("b", finding.right.documentId)
    }
}
