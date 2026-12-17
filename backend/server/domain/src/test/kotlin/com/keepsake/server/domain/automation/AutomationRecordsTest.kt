package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationRecordsTest {
    @Test
    fun `suggestions and audit records require identity and evidence`() {
        val suggestion = SuggestionRecord("s1", "acct-a", "INVOICE_DUE", "d1", "f1", "due_date", "2026-06-01", "document d1", false, "k1", createdAt = 1L)
        org.assertj.core.api.Assertions.assertThat(suggestion.status).isEqualTo("PENDING")
        assertThatThrownBy { suggestion.copy(dedupeKey = "") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { suggestion.copy(documentId = " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { AuditRecord("a1", "acct-a", phase = "PLAN", message = " ", occurredAt = 1L) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
