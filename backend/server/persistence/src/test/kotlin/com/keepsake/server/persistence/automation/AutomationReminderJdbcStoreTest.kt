package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.NotificationRecord
import com.keepsake.server.domain.automation.ReminderRecord
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AutomationReminderJdbcStoreTest {
    private val store = AutomationReminderJdbcStore(AutomationDbFixture.jdbc)
    @Test
    fun `reminders update in place and notification dedupe is enforced`() {
        val account = AutomationDbFixture.account()
        val now = 1_000_000L
        val reminder = ReminderRecord("rm-${account}", account.toString(), "Renew", dueAt = now, createdAt = now)
        store.saveReminder(reminder)
        assertThat(store.saveReminder(reminder.copy(title = "Renew policy")).title).isEqualTo("Renew policy")
        assertThat(store.reminders(account.toString()).single().title).isEqualTo("Renew policy")
        assertThat(store.reminder(account.toString(), reminder.id)?.dueAt).isEqualTo(now)
        val notification = NotificationRecord("n-${account}", account.toString(), "Due", "Body", "INVOICE", dedupeKey = "k-${account}", createdAt = now, scheduledAt = now)
        store.saveNotification(notification)
        assertThat(store.saveNotification(notification.copy(id = "dup-${account}", title = "Duplicate")).id).isEqualTo(notification.id)
        assertThat(store.saveNotification(notification.copy(status = com.keepsake.server.domain.automation.NotificationStatus.DISPATCHED)).status)
            .isEqualTo(com.keepsake.server.domain.automation.NotificationStatus.DISPATCHED)
        assertThat(store.notifications(account.toString()).single().title).isEqualTo("Due")
        assertThat(store.notify(account.toString(), notification.id)?.status).isEqualTo(com.keepsake.server.domain.automation.NotificationStatus.DISPATCHED)
    }
}
