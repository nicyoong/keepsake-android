package com.keepsake.domain.automation

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class ReminderPriority { LOW, NORMAL, HIGH, URGENT }

@Serializable
enum class ReminderStatus { UPCOMING, DUE, OVERDUE, COMPLETED, DISMISSED, CANCELLED }

@Serializable
data class ReminderHistoryEntry(val action: String, val at: Long, val detail: String? = null)

/** First class reminder linked to a document, entity, timeline event or rule. */
@Serializable
data class AutomationReminder(
    val id: String, val accountId: String, val title: String, val description: String = "",
    val dueAt: Long, val dueDate: String? = null, val scheduleKey: String? = null,
    val priority: ReminderPriority = ReminderPriority.NORMAL,
    val status: ReminderStatus = ReminderStatus.UPCOMING,
    val documentId: String? = null, val entityId: String? = null, val timelineEventId: String? = null,
    val ruleId: String? = null, val createdAt: Long, val updatedAt: Long = createdAt,
    val completedAt: Long? = null, val dismissedAt: Long? = null,
    val history: List<ReminderHistoryEntry> = emptyList(),
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank()) { "reminder identity is required" }
        require(title.isNotBlank() && title.length <= 200) { "reminder title is invalid" }
        require(updatedAt >= createdAt) { "reminder time must move forward" }
    }

    val isActive: Boolean get() = status in ACTIVE
    val localDate: LocalDate? get() = dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    companion object {
        val ACTIVE = setOf(ReminderStatus.UPCOMING, ReminderStatus.DUE, ReminderStatus.OVERDUE)
    }
}
