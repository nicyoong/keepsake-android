package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationEventValidatorTest {
    private fun event(payload: Map<String, String> = mapOf("fieldId" to " f1 ", "fieldName" to "expiration_date")) =
        DomainEvent("e1", "acct-a", EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", 1_000L, payload = payload)

    @Test
    fun `normalization trims payload and enforces account scope`() {
        val clean = AutomationEventValidator.validate(event(), "acct-a")
        assertThat(clean.payload).containsEntry("fieldId", "f1").containsEntry("fieldName", "expiration_date")
        assertThatThrownBy { AutomationEventValidator.validate(event(), "acct-b") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { AutomationEventValidator.validate(event(mapOf("fieldId" to "f1", "script" to "x"))) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { AutomationEventValidator.validate(event(mapOf("fieldId" to "f1"))) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy {
            AutomationEventValidator.validate(DomainEvent("e2", "acct-a", EventType.TIMELINE_EVENT_CREATED, "document", "d1", 1L))
        }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
