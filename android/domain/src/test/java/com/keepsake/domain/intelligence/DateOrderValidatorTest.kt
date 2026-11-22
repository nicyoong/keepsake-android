package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateOrderValidatorTest {

    private fun field(name: String, value: String) = ExtractedField(
        id = ExtractedField.idFor("d1", name, 1),
        documentId = "d1",
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = 1,
        value = value,
        normalizedValue = value,
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
    )

    @Test
    fun `a due date before the issue date is flagged and lowered`() {
        val report = DateOrderValidator.validate(
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.ISSUE_DATE, "2026-02-01"), field(FieldNames.DUE_DATE, "2026-01-01")),
        )
        assertEquals("due_before_issue", report.issues.single().code)
        assertEquals(IssueSeverity.REVIEW, report.issues.single().severity)
        assertTrue(report.fields.all { it.confidence == Confidence.MEDIUM })
    }

    @Test
    fun `correct date order leaves the fields unchanged`() {
        val report = DateOrderValidator.validate(
            DocumentCategory.INVOICE,
            listOf(field(FieldNames.ISSUE_DATE, "2026-01-01"), field(FieldNames.DUE_DATE, "2026-02-01")),
        )
        assertTrue(report.issues.isEmpty())
        assertTrue(report.fields.all { it.confidence == Confidence.HIGH })
    }
}
