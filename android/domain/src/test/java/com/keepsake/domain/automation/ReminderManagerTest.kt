package com.keepsake.domain.automation

import org.junit.Assert.*
import org.junit.Test

class ReminderManagerTest {
    private val reminder = AutomationReminder("rem1", "acct-a", "Insurance expires", dueAt = 10_000L, documentId = "d1", ruleId = "r1", createdAt = 1_000L)

    @Test fun `complete and dismiss keep history and prevent later actions`() {
        val completed = ReminderManager.complete(reminder, "acct-a", 5_000L)
        assertEquals(ReminderStatus.COMPLETED, completed.status); assertEquals(listOf("COMPLETED"), completed.history.map { it.action })
        assertThrows(IllegalArgumentException::class.java) { ReminderManager.complete(completed, "acct-a", 6_000L) }
        val dismissed = ReminderManager.dismiss(reminder, "acct-a", 6_000L)
        assertEquals(ReminderStatus.DISMISSED, dismissed.status); assertEquals("rem1", dismissed.id)
    }

    @Test fun `snooze reschedule and reopen update due dates and history`() {
        val snoozed = ReminderManager.snooze(reminder, "acct-a", 20_000L, 5_000L)
        assertEquals(20_000L, snoozed.dueAt); assertEquals("SNOOZED", snoozed.history.last().action)
        val rescheduled = ReminderManager.reschedule(reminder, "acct-a", 30_000L, 5_000L)
        assertEquals(ReminderStatus.UPCOMING, rescheduled.status); assertEquals("RESCHEDULED", rescheduled.history.last().action)
        val reopened = ReminderManager.reopen(ReminderManager.complete(reminder, "acct-a", 5_000L), "acct-a", 20_000L)
        assertEquals(ReminderStatus.OVERDUE, reopened.status); assertNull(reopened.completedAt); assertEquals(2, reopened.history.size)
    }

    @Test fun `other accounts and past snoozes are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { ReminderManager.complete(reminder, "acct-b", 5_000L) }
        assertThrows(IllegalArgumentException::class.java) { ReminderManager.snooze(reminder, "acct-a", 1_000L, 5_000L) }
        assertThrows(IllegalArgumentException::class.java) { ReminderManager.cancel(reminder.copy(accountId = "b"), "acct-a", 5_000L) }
    }
}
