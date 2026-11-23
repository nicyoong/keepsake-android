package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.EventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCategoryTest {

    @Test
    fun `extracted types map to product categories`() {
        assertEquals(EventCategory.PAYMENT_DUE, EventCategory.from(EventType.PAYMENT_DUE, null))
        assertEquals(EventCategory.INVOICE_ISSUED, EventCategory.from(EventType.INVOICE_ISSUE, null))
        assertEquals(EventCategory.CONTRACT_EFFECTIVE, EventCategory.from(EventType.CONTRACT_EFFECTIVE, null))
        assertEquals(EventCategory.PURCHASE_DATE, EventCategory.from(EventType.TRANSACTION, null))
        assertEquals(EventCategory.DOCUMENT_ISSUED, EventCategory.from(EventType.DOCUMENT_DATE, null))
    }

    @Test
    fun `a renewal uses the document category`() {
        assertEquals(
            EventCategory.POLICY_RENEWAL,
            EventCategory.from(EventType.RENEWAL, DocumentCategory.INSURANCE),
        )
        assertEquals(
            EventCategory.SUBSCRIPTION_RENEWAL,
            EventCategory.from(EventType.RENEWAL, DocumentCategory.RECEIPT),
        )
        assertEquals(
            EventCategory.CONTRACT_EXPIRATION,
            EventCategory.from(EventType.RENEWAL, DocumentCategory.CONTRACT),
        )
    }

    @Test
    fun `tax expiration is a tax deadline and a missing type is custom`() {
        assertEquals(
            EventCategory.TAX_DEADLINE,
            EventCategory.from(EventType.CONTRACT_EXPIRATION, DocumentCategory.TAX),
        )
        assertEquals(EventCategory.CUSTOM, EventCategory.from(null, null))
    }

    @Test
    fun `only actionable categories are deadlines`() {
        assertTrue(EventCategory.PAYMENT_DUE.deadline)
        assertTrue(EventCategory.APPOINTMENT.deadline)
        assertFalse(EventCategory.DOCUMENT_ISSUED.deadline)
        assertFalse(EventCategory.TRAVEL_DATE.deadline)
    }
}
