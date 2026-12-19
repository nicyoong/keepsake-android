package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EventNormalizerTest {
    private val normalizer = EventNormalizer()
    private fun event(
        type: DomainEventType = DomainEventType.EXTRACTED_FIELD_CONFIRMED, accountId: String = "acct-a",
        aggregateType: String = "document", payload: Map<String, String> = mapOf("fieldId" to " f1 ", "fieldName" to "expiration_date"),
    ) = DomainEvent("e1", type, accountId, aggregateType, "d1", 1_000L, payload = payload)

    @Test
    fun `normalization trims sorted payload fields`() {
        val result = normalizer.normalize(event(), expectedAccountId = "acct-a")
        assertEquals(mapOf("fieldId" to "f1", "fieldName" to "expiration_date"), result.payload)
        assertTrue(normalizer.supports(DomainEventType.DOCUMENT_IMPORTED, 1))
        assertFalse(normalizer.supports(DomainEventType.DOCUMENT_IMPORTED, 2))
    }

    @Test
    fun `wrong account aggregate or payload is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { normalizer.normalize(event(accountId = "acct-b"), "acct-a") }
        assertThrows(IllegalArgumentException::class.java) { normalizer.normalize(event(type = DomainEventType.DOCUMENT_IMPORTED, aggregateType = "timeline_event")) }
        assertThrows(IllegalArgumentException::class.java) { normalizer.normalize(event(payload = mapOf("fieldId" to "f1", "fieldName" to "expiration_date", "script" to "x"))) }
        assertThrows(IllegalArgumentException::class.java) { normalizer.normalize(event(payload = mapOf("fieldId" to "f1"))) }
        assertThrows(IllegalArgumentException::class.java) { normalizer.normalize(event(type = DomainEventType.TIMELINE_EVENT_CREATED, aggregateType = "document")) }
    }
}
