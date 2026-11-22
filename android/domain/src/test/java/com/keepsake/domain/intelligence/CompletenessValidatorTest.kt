package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletenessValidatorTest {

    private fun field(name: String) = ExtractedField(
        id = ExtractedField.idFor("d1", name, 1),
        documentId = "d1",
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = 1,
        value = "x",
        normalizedValue = "x",
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
    )

    @Test
    fun `a missing invoice total is reported`() {
        val report = CompletenessValidator.validate(
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.INVOICE_NUMBER), field(FieldNames.ISSUE_DATE)),
        )
        assertEquals(FieldNames.TOTAL, report.issues.single().fieldName)
        assertEquals(IssueSeverity.WARNING, report.issues.single().severity)
    }

    @Test
    fun `a complete invoice has no missing field issue`() {
        val report = CompletenessValidator.validate(
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.INVOICE_NUMBER), field(FieldNames.ISSUE_DATE), field(FieldNames.TOTAL)),
        )
        assertTrue(report.issues.isEmpty())
    }

    @Test
    fun `a general document has no required fields`() {
        assertTrue(
            CompletenessValidator.validate(DocumentCategory.GENERAL, emptyList()).issues.isEmpty(),
        )
    }
}
