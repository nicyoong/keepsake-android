package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractedFieldTest {

    private fun field(status: ReviewStatus = ReviewStatus.MACHINE) = ExtractedField(
        id = ExtractedField.idFor("d1", FieldNames.TOTAL, 1),
        documentId = "d1",
        name = FieldNames.TOTAL,
        label = "Total",
        sequence = 1,
        value = "1250.00",
        normalizedValue = "1250.00",
        currency = "MYR",
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
        status = status,
    )

    @Test
    fun `field ids are stable for one document and occurrence`() {
        assertEquals("d1:f:total_amount:2", ExtractedField.idFor("d1", FieldNames.TOTAL, 2))
    }

    @Test
    fun `machine values stay distinct from user reviewed values`() {
        assertFalse(field().isUserReviewed)
        assertTrue(field(ReviewStatus.CONFIRMED).isUserReviewed)
        assertTrue(field(ReviewStatus.EDITED).isUserReviewed)
    }

    @Test
    fun `an edited value keeps its user status and currency`() {
        val edited = field(ReviewStatus.EDITED)
        assertEquals("MYR", edited.currency)
        assertEquals(ReviewStatus.EDITED, edited.status)
    }
}
