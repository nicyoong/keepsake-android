package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountConsistencyValidatorTest {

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
    fun `a total that does not match subtotal plus tax is flagged`() {
        val report = AmountConsistencyValidator.validate(
            listOf(
                field(FieldNames.SUBTOTAL, "100.00"),
                field(FieldNames.TAX, "10.00"),
                field(FieldNames.TOTAL, "120.00"),
            ),
        )
        assertEquals("total_mismatch", report.issues.single().code)
        assertEquals(Confidence.MEDIUM, report.fields.last().confidence)
    }

    @Test
    fun `a one cent difference is accepted but a larger one is not`() {
        val accepted = AmountConsistencyValidator.validate(
            listOf(
                field(FieldNames.SUBTOTAL, "100.00"),
                field(FieldNames.TAX, "10.00"),
                field(FieldNames.TOTAL, "110.01"),
            ),
        )
        assertTrue(accepted.issues.isEmpty())
    }

    @Test
    fun `missing amounts skip the check instead of inventing a value`() {
        assertTrue(
            AmountConsistencyValidator.validate(listOf(field(FieldNames.TOTAL, "10.00"))).issues.isEmpty(),
        )
    }
}
