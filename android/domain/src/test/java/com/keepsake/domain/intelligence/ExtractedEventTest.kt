package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtractedEventTest {

    @Test
    fun `an event keeps a date only value with no instant`() {
        val event = ExtractedEvent(
            id = "e1",
            type = EventType.PAYMENT_DUE,
            date = LocalDate.of(2026, 2, 1),
            title = "Payment due",
            confidence = Confidence.HIGH,
        )
        assertEquals(LocalDate.of(2026, 2, 1), event.date)
        assertNull(event.startAt)
        assertEquals("Payment due", event.type.label)
    }

    @Test
    fun `event ids and statuses are explicit`() {
        val event = ExtractedEvent(
            id = "d1:event:payment_due:0",
            type = EventType.PAYMENT_DUE,
            date = null,
            title = "Payment due",
            confidence = Confidence.LOW,
            status = ReviewStatus.UNCERTAIN,
        )
        assertEquals(ReviewStatus.UNCERTAIN, event.status)
    }
}
