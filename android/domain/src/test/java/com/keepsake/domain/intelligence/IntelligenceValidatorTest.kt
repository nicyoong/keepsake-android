package com.keepsake.domain.intelligence

import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceValidatorTest {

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
        )

    @Test
    fun `an empty invoice reports its missing fields`() {
        val report = IntelligenceValidator.validate(DocumentCategory.INVOICE, emptyList())
        assertTrue(report.issues.any { it.code == "missing_field" })
    }

    @Test
    fun `date and amount conflicts are both reported`() {
        val report = IntelligenceValidator.validate(
            DocumentCategory.INVOICE,
            listOf(
                field(FieldNames.INVOICE_NUMBER, "INV-1"),
                field(FieldNames.ISSUE_DATE, "2026-02-01"),
                field(FieldNames.DUE_DATE, "2026-01-01"),
                field(FieldNames.SUBTOTAL, "100.00"),
                field(FieldNames.TAX, "10.00"),
                field(FieldNames.TOTAL, "120.00"),
            ),
        )
        assertTrue(report.issues.any { it.code == "due_before_issue" })
        assertTrue(report.issues.any { it.code == "total_mismatch" })
    }
}
