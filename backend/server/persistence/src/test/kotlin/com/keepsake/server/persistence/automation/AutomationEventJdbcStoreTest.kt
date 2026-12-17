package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.DomainEvent
import com.keepsake.server.domain.automation.EventType
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationEventJdbcStoreTest {
    private val store = AutomationEventJdbcStore(AutomationDbFixture.jdbc)

    @Test
    fun `events are idempotent scoped retried and owned documents are checked`() {
        val account = AutomationDbFixture.account()
        val document = AutomationDbFixture.document(account)
        val now = 1_000_000L
        val event = DomainEvent("e-${account}", account.toString(), EventType.DOCUMENT_IMPORTED, "document", document.toString(), now)
        assertThat(store.enqueueEvent(event)).isTrue()
        assertThat(store.enqueueEvent(event)).isFalse()
        assertThat(store.pendingEvents(now, 10).map { it.event.id }).contains(event.id)
        assertThat(store.markEventRetry(account.toString(), event.id, now + 5, false, now)).isTrue()
        assertThat(store.pendingEvents(now + 1, 10).map { it.event.id }).doesNotContain(event.id)
        assertThat(store.markEventProcessed(account.toString(), event.id, now + 5)).isTrue()
        assertThat(store.pendingEvents(now + 100, 10).map { it.event.id }).doesNotContain(event.id)
        assertThat(store.documentOwned(account.toString(), document.toString())).isTrue()
        assertThat(store.documentOwned(UUID.randomUUID().toString(), document.toString())).isFalse()
        assertThat(store.accountsWithDueNotifications(now)).isEmpty()
    }
}
