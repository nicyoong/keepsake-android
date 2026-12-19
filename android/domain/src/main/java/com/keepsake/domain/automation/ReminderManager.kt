package com.keepsake.domain.automation

/** Explicit reminder state changes with append only history. */
object ReminderManager {
    fun complete(reminder: AutomationReminder, accountId: String, now: Long): AutomationReminder {
        requireOwned(reminder, accountId); require(reminder.isActive) { "only active reminders can be completed" }
        return reminder.copy(
            status = ReminderStatus.COMPLETED, completedAt = now, updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("COMPLETED", now),
        )
    }
    fun dismiss(reminder: AutomationReminder, accountId: String, now: Long): AutomationReminder {
        requireOwned(reminder, accountId); require(reminder.isActive) { "only active reminders can be dismissed" }
        return reminder.copy(
            status = ReminderStatus.DISMISSED, dismissedAt = now, updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("DISMISSED", now),
        )
    }
    fun cancel(reminder: AutomationReminder, accountId: String, now: Long, reason: String? = null): AutomationReminder {
        requireOwned(reminder, accountId); require(reminder.isActive) { "only active reminders can be cancelled" }
        return reminder.copy(
            status = ReminderStatus.CANCELLED, updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("CANCELLED", now, reason),
        )
    }
    fun snooze(reminder: AutomationReminder, accountId: String, until: Long, now: Long): AutomationReminder {
        requireOwned(reminder, accountId); require(reminder.isActive) { "only active reminders can be snoozed" }
        require(until > now) { "snooze must move forward" }
        return reminder.copy(
            dueAt = until, status = ReminderStatus.UPCOMING, updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("SNOOZED", now, until.toString()),
        )
    }
    fun reschedule(reminder: AutomationReminder, accountId: String, dueAt: Long, now: Long): AutomationReminder {
        requireOwned(reminder, accountId); require(!reminder.isTerminal) { "terminal reminders cannot be rescheduled" }
        require(dueAt > 0) { "reschedule needs a due time" }
        return reminder.copy(
            dueAt = dueAt, status = statusFor(dueAt, now), updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("RESCHEDULED", now, dueAt.toString()),
        )
    }
    fun reopen(reminder: AutomationReminder, accountId: String, now: Long): AutomationReminder {
        requireOwned(reminder, accountId)
        require(reminder.status in setOf(ReminderStatus.COMPLETED, ReminderStatus.DISMISSED)) {
            "only completed or dismissed reminders can be reopened"
        }
        return reminder.copy(
            status = statusFor(reminder.dueAt, now), completedAt = null, dismissedAt = null, updatedAt = now,
            history = reminder.history + ReminderHistoryEntry("REOPENED", now),
        )
    }
    fun statusFor(dueAt: Long, now: Long): ReminderStatus =
        if (now < dueAt) ReminderStatus.UPCOMING else ReminderStatus.OVERDUE

    private fun requireOwned(reminder: AutomationReminder, accountId: String) {
        require(reminder.accountId == accountId) { "reminder belongs to another account" }
    }
}

private val AutomationReminder.isTerminal: Boolean
    get() = status in setOf(ReminderStatus.COMPLETED, ReminderStatus.DISMISSED, ReminderStatus.CANCELLED)
