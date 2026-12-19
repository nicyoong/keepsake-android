package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationEventTest {
    @Test
    fun `events carry references and bounded payloads only`() {
        val event = DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", 1_000L, payload = mapOf("fieldId" to "f1"))
        assertThat(event.correlationId).isEqualTo("e1")
        assertThat(event.schemaVersion).isEqualTo(1)
        assertThatThrownBy { DomainEvent("e1", "acct-a", EventType.DOCUMENT_IMPORTED, "document", "d1", 1L, payload = mapOf("content" to "secret")) }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { DomainEvent(" ", "acct-a", EventType.DOCUMENT_IMPORTED, "document", "d1", 1L) }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { DomainEvent("e1", "acct-a", EventType.DOCUMENT_IMPORTED, "document", "d1", 1L, schemaVersion = 2) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
