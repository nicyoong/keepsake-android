package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.AuditRecord
import com.keepsake.server.domain.automation.SuggestionRecord
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationSuggestionAuditJdbcStoreTest {
    private val store = AutomationSuggestionAuditJdbcStore(AutomationDbFixture.jdbc)

    @Test
    fun `suggestions enforce dedupe and audit records are scoped by owner`() {
        val account = AutomationDbFixture.account()
        val document = AutomationDbFixture.document(account)
        val suggestion = SuggestionRecord("s-${account}", account.toString(), "INVOICE_DUE", document.toString(), null, "due_date", "2026-06-01", "evidence", false, "k-${account}", createdAt = 10L)
        store.saveSuggestion(suggestion)
        assertThat(store.saveSuggestion(suggestion.copy(id = "dup-${account}")).id).isEqualTo(suggestion.id)
        store.saveSuggestion(suggestion.copy(status = "APPROVED"))
        assertThat(store.suggestion(account.toString(), suggestion.id)?.status).isEqualTo("APPROVED")
        assertThat(store.suggestions(account.toString()).single().value).isEqualTo("2026-06-01")
        store.appendAudit(AuditRecord("a-${account}", account.toString(), eventId = "e1", phase = "TEST", message = "ok", occurredAt = 10L))
        assertThat(store.audits(account.toString(), 10).single().phase).isEqualTo("TEST")
    }
}
