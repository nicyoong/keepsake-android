package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventTypeMappingTest {

    @Test
    fun `invoice and coverage fields map to their meanings`() {
        assertEquals(
            EventType.PAYMENT_DUE,
            EventTypeMapping.typeFor(DocumentCategory.INVOICE, FieldNames.DUE_DATE),
        )
        assertEquals(
            EventType.COVERAGE_START,
            EventTypeMapping.typeFor(DocumentCategory.INSURANCE, FieldNames.COVERAGE_START),
        )
    }

    @Test
    fun `an expiration date is only a contract event`() {
        assertEquals(
            EventType.CONTRACT_EXPIRATION,
            EventTypeMapping.typeFor(DocumentCategory.CONTRACT, FieldNames.EXPIRATION_DATE),
        )
        assertNull(EventTypeMapping.typeFor(DocumentCategory.INSURANCE, FieldNames.EXPIRATION_DATE))
    }

    @Test
    fun `an unrelated field has no event meaning`() {
        assertNull(EventTypeMapping.typeFor(DocumentCategory.INVOICE, FieldNames.TOTAL))
    }
}
