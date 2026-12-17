package com.keepsake.domain.automation

import kotlinx.serialization.Serializable

@Serializable
data class AutomationNotification(
    val id: String, val accountId: String, val title: String, val body: String, val category: String,
    val priority: NotificationPriority = NotificationPriority.DEFAULT,
    val channel: NotificationChannel = NotificationChannel.IN_APP,
    val status: NotificationStatus = NotificationStatus.SCHEDULED,
    val deepLinkType: String? = null, val deepLinkId: String? = null, val documentId: String? = null,
    val dedupeKey: String, val createdAt: Long, val scheduledAt: Long,
    val dispatchedAt: Long? = null, val deliveredAt: Long? = null, val readAt: Long? = null,
    val dismissedAt: Long? = null, val attempts: Int = 0, val failure: String? = null,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && dedupeKey.isNotBlank()) { "notification identity is required" }
        require(title.isNotBlank() && title.length <= 200) { "notification title is invalid" }
        require(attempts >= 0) { "notification attempts must not be negative" }
    }

    fun dispatched(at: Long): AutomationNotification {
        require(status == NotificationStatus.SCHEDULED) { "only scheduled notifications can be dispatched" }
        return copy(status = NotificationStatus.DISPATCHED, dispatchedAt = at, attempts = attempts + 1)
    }

    fun delivered(at: Long): AutomationNotification {
        require(status == NotificationStatus.DISPATCHED && dispatchedAt != null) { "notification must be dispatched first" }
        return copy(status = NotificationStatus.DELIVERED, deliveredAt = at, failure = null)
    }

    fun failed(reason: String, at: Long): AutomationNotification {
        require(status in setOf(NotificationStatus.SCHEDULED, NotificationStatus.DISPATCHED)) { "notification cannot fail now" }
        return copy(status = NotificationStatus.FAILED, attempts = attempts + 1, failure = reason.take(200), deliveredAt = null)
    }

    fun suppress(): AutomationNotification {
        require(status == NotificationStatus.SCHEDULED) { "only scheduled notifications can be suppressed" }
        return copy(status = NotificationStatus.SUPPRESSED)
    }

    fun markRead(at: Long): AutomationNotification {
        require(status == NotificationStatus.DELIVERED) { "only delivered notifications can be read" }
        return copy(status = NotificationStatus.READ, readAt = at)
    }

    fun dismiss(at: Long): AutomationNotification {
        require(status in setOf(NotificationStatus.DELIVERED, NotificationStatus.READ)) { "notification cannot be dismissed" }
        return copy(status = NotificationStatus.DISMISSED, dismissedAt = at)
    }
}
