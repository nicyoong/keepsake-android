package com.keepsake.server.domain.automation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationReminderModelsTest {
    private val reminder = ReminderRecord("rem1", "acct-a", "Policy", dueAt = 10_000L, createdAt = 1_000L)

    @Test
    fun `reminder lifecycle preserves history and rejects wrong owners`() {
        val snoozed = ReminderLifecycle.snooze(reminder, "acct-a", 20_000L, 5_000L)
        assertThat(snoozed.dueAt).isEqualTo(20_000L)
        assertThat(snoozed.history).contains("SNOOZED")
        val completed = ReminderLifecycle.complete(reminder, "acct-a", 5_000L)
        assertThat(completed.completedAt).isEqualTo(5_000L)
        assertThat(completed.active).isFalse()
        assertThat(ReminderLifecycle.dismiss(reminder, "acct-a", 4_000L).status).isEqualTo(ReminderStatus.DISMISSED)
        assertThat(ReminderLifecycle.cancel(reminder, "acct-a", 4_000L).status).isEqualTo(ReminderStatus.CANCELLED)
        assertThatThrownBy { ReminderLifecycle.complete(reminder, "acct-b", 5_000L) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { ReminderLifecycle.snooze(reminder, "acct-a", 4_000L, 5_000L) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
