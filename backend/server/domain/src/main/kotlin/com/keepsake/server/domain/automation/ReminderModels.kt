package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class ReminderStatus { UPCOMING, DUE, OVERDUE, COMPLETED, DISMISSED, CANCELLED }

@Serializable
data class ReminderRecord(
    val id: String, val accountId: String, val title: String, val description: String = "",
    val dueAt: Long, val dueDate: String? = null, val priority: String = "NORMAL",
    val status: ReminderStatus = ReminderStatus.UPCOMING, val documentId: String? = null,
    val ruleId: String? = null, val originExecutionId: String? = null, val scheduleKey: String? = null,
    val createdAt: Long, val updatedAt: Long = createdAt, val completedAt: Long? = null,
    val history: List<String> = emptyList(),
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && title.isNotBlank()) { "reminder identity is required" }
        require(dueAt > 0 && updatedAt >= createdAt) { "reminder time is invalid" }
    }

    val active: Boolean get() = status in setOf(ReminderStatus.UPCOMING, ReminderStatus.DUE, ReminderStatus.OVERDUE)
}

object ReminderLifecycle {
    fun complete(reminder: ReminderRecord, accountId: String, now: Long): ReminderRecord {
        require(reminder.accountId == accountId && reminder.active) { "reminder cannot be completed" }
        return reminder.copy(status = ReminderStatus.COMPLETED, completedAt = now, updatedAt = now, history = reminder.history + "COMPLETED")
    }
    fun dismiss(reminder: ReminderRecord, accountId: String, now: Long): ReminderRecord {
        require(reminder.accountId == accountId && reminder.active) { "reminder cannot be dismissed" }
        return reminder.copy(status = ReminderStatus.DISMISSED, updatedAt = now, history = reminder.history + "DISMISSED")
    }
    fun cancel(reminder: ReminderRecord, accountId: String, now: Long): ReminderRecord {
        require(reminder.accountId == accountId && reminder.active) { "reminder cannot be cancelled" }
        return reminder.copy(status = ReminderStatus.CANCELLED, updatedAt = now, history = reminder.history + "CANCELLED")
    }
    fun snooze(reminder: ReminderRecord, accountId: String, until: Long, now: Long): ReminderRecord {
        require(reminder.accountId == accountId && reminder.active && until > now) { "reminder cannot be snoozed" }
        return reminder.copy(dueAt = until, status = ReminderStatus.UPCOMING, updatedAt = now, history = reminder.history + "SNOOZED")
    }
}
