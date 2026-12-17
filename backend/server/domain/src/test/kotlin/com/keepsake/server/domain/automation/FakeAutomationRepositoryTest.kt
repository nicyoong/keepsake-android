package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FakeAutomationRepositoryTest {
    @Test
    fun `fake repository enforces duplicate event ids and account scoping`() {
        val repo = FakeAutomationRepository()
        val event = DomainEvent("e1", "acct-a", EventType.DOCUMENT_IMPORTED, "document", "d1", 1_000L)
        assertThat(repo.enqueueEvent(event)).isTrue()
        assertThat(repo.enqueueEvent(event)).isFalse()
        repo.saveRule(AutomationTemplates.build("INVOICE_DUE", "acct-a", 1L))
        assertThat(repo.rules("acct-a")).hasSize(1)
        assertThat(repo.rules("acct-b")).isEmpty()
    }
}
