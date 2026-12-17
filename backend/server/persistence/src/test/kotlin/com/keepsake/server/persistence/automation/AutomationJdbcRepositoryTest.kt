package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.DomainEvent
import com.keepsake.server.domain.automation.EventType
import com.keepsake.server.domain.automation.NotificationRecord
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationJdbcRepositoryTest {
    private val repo = JdbcAutomationRepository(AutomationDbFixture.jdbc)

    @Test
    fun `repository delegates account scoped operations and finds due accounts`() {
        val account = AutomationDbFixture.account()
        val document = AutomationDbFixture.document(account)
        val now = 1_000_000L
        repo.enqueueEvent(DomainEvent("e-${account}", account.toString(), EventType.DOCUMENT_IMPORTED, "document", document.toString(), now))
        assertThat(repo.pendingEvents(now, 5).map { it.event.id }).contains("e-${account}")
        assertThat(repo.documentOwned(account.toString(), document.toString())).isTrue()
        repo.saveNotification(NotificationRecord("n-${account}", account.toString(), "Due", "Body", "INVOICE", dedupeKey = "k-${account}", createdAt = now, scheduledAt = now))
        assertThat(repo.accountsWithDueNotifications(now + 1)).contains(account.toString())
        assertThat(repo.notifications(account.toString()).single().title).isEqualTo("Due")
        assertThat(repo.audits(account.toString(), 5)).isEmpty()
    }
}
