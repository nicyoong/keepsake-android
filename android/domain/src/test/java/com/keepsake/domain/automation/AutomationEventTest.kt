package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AutomationEventTest {
    private fun event(
        id: String = "e1", accountId: String = "acct-a", schema: Int = 1,
        payload: Map<String, String> = mapOf("fieldId" to "f1"), correlationId: String = id,
    ) = DomainEvent(
        id = id, type = DomainEventType.EXTRACTED_FIELD_CONFIRMED, accountId = accountId,
        aggregateType = "document", aggregateId = "d1", occurredAt = 1_000L,
        schemaVersion = schema, payload = payload, correlationId = correlationId,
    )

    @Test
    fun `a valid event keeps references and correlation`() {
        val result = event(correlationId = "corr-1")
        assertEquals("e1", result.id)
        assertEquals("document", result.aggregateType)
        assertEquals("d1", result.aggregateId)
        assertEquals(1_000L, result.occurredAt)
        assertEquals("corr-1", result.correlationId)
    }

    @Test
    fun `event rejects bad identity content payloads and versions`() {
        assertThrows(IllegalArgumentException::class.java) { event(id = " ") }
        assertThrows(IllegalArgumentException::class.java) { event(accountId = "") }
        assertThrows(IllegalArgumentException::class.java) { event(schema = 2) }
        assertThrows(IllegalArgumentException::class.java) { event(payload = mapOf("content" to "secret")) }
        assertThrows(IllegalArgumentException::class.java) { event(payload = mapOf("fieldId" to "x".repeat(501))) }
        assertThrows(IllegalArgumentException::class.java) {
            event(payload = (1..13).associate { "k$it" to "v" })
        }
    }
}
