package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateValueValidatorTest {

    private fun field(name: String, value: String, sequence: Int = 1) = ExtractedField(
        id = ExtractedField.idFor("d1", name, sequence),
        documentId = "d1",
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = sequence,
        value = value,
        normalizedValue = value,
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
    )

    @Test
    fun `two different totals conflict and are lowered`() {
        val report = DuplicateValueValidator.validate(
            listOf(field(FieldNames.TOTAL, "10.00", 1), field(FieldNames.TOTAL, "20.00", 2)),
        )
        assertEquals("conflicting_values", report.issues.single().code)
        assertTrue(report.fields.all { it.confidence == Confidence.MEDIUM })
    }

    @Test
    fun `repeatable parties do not conflict`() {
        val report = DuplicateValueValidator.validate(
            listOf(field(FieldNames.PARTY, "A", 1), field(FieldNames.PARTY, "B", 2)),
        )
        assertTrue(report.issues.isEmpty())
    }
}
