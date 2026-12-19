package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationReminderTest {
    @Test
    fun `reminder exposes civil date and validates identity`() {
        val reminder = AutomationReminder(
            id = "rem1", accountId = "acct-a", title = "Policy expires", dueAt = 10_000L,
            dueDate = "2026-06-15", createdAt = 1_000L,
        )
        assertEquals("2026-06-15", reminder.localDate.toString())
        assertTrue(reminder.isActive)
        assertEquals(ReminderPriority.NORMAL, reminder.priority)
        assertThrows(IllegalArgumentException::class.java) { reminder.copy(id = "") }
        assertThrows(IllegalArgumentException::class.java) { reminder.copy(title = " ") }
        assertThrows(IllegalArgumentException::class.java) { reminder.copy(updatedAt = 500L) }
        assertEquals(null, reminder.copy(dueDate = "bad").localDate)
    }
}
