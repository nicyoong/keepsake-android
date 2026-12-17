package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@Serializable
enum class NotificationStatus { SCHEDULED, DISPATCHED, DELIVERED, FAILED, SUPPRESSED, READ, DISMISSED }

@Serializable
data class NotificationRecord(
    val id: String, val accountId: String, val title: String, val body: String, val category: String,
    val channel: String = "IN_APP", val priority: String = "DEFAULT",
    val status: NotificationStatus = NotificationStatus.SCHEDULED, val deepLinkId: String? = null,
    val documentId: String? = null, val dedupeKey: String, val createdAt: Long, val scheduledAt: Long,
    val deliveredAt: Long? = null, val readAt: Long? = null, val dismissedAt: Long? = null,
    val attempts: Int = 0, val failure: String? = null,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && dedupeKey.isNotBlank()) { "notification identity is required" }
        require(title.isNotBlank() && title.length <= 200 && attempts >= 0) { "notification content is invalid" }
    }
    fun dispatched(at: Long): NotificationRecord {
        require(status == NotificationStatus.SCHEDULED) { "notification cannot be dispatched" }
        return copy(status = NotificationStatus.DISPATCHED, attempts = attempts + 1)
    }
    fun delivered(at: Long): NotificationRecord {
        require(status == NotificationStatus.DISPATCHED) { "notification must be dispatched first" }
        return copy(status = NotificationStatus.DELIVERED, deliveredAt = at, failure = null)
    }
    fun failed(reason: String): NotificationRecord {
        require(status in setOf(NotificationStatus.SCHEDULED, NotificationStatus.DISPATCHED)) { "notification cannot fail" }
        return copy(status = NotificationStatus.FAILED, attempts = attempts + 1, failure = reason.take(200))
    }
    fun markRead(at: Long): NotificationRecord {
        require(status == NotificationStatus.DELIVERED) { "only delivered notifications can be read" }
        return copy(status = NotificationStatus.READ, readAt = at)
    }
    fun dismiss(at: Long): NotificationRecord {
        require(status in setOf(NotificationStatus.DELIVERED, NotificationStatus.READ)) { "notification cannot be dismissed" }
        return copy(status = NotificationStatus.DISMISSED, dismissedAt = at)
    }
}

data class NotificationPreference(
    val accountId: String, val timezone: String = "UTC", val quietStart: String? = null,
    val quietEnd: String? = null, val detailsEnabled: Boolean = false,
) {
    init {
        require(accountId.isNotBlank() && runCatching { ZoneId.of(timezone) }.isSuccess) { "preference is invalid" }
        require((quietStart == null) == (quietEnd == null)) { "quiet hours need both bounds" }
        if (quietStart != null && quietEnd != null) {
            require(runCatching { LocalTime.parse(quietStart) }.isSuccess && runCatching { LocalTime.parse(quietEnd) }.isSuccess) { "quiet hours must use HH:mm" }
        }
    }
}
object NotificationPolicy {
    fun isQuiet(pref: NotificationPreference, instant: Instant): Boolean {
        val start = pref.quietStart ?: return false
        val end = pref.quietEnd ?: return false
        val time = instant.atZone(ZoneId.of(pref.timezone)).toLocalTime()
        val s = LocalTime.parse(start); val e = LocalTime.parse(end)
        return if (s <= e) !time.isBefore(s) && time.isBefore(e) else !time.isBefore(s) || time.isBefore(e)
    }
    fun preview(pref: NotificationPreference, title: String, body: String): Pair<String, String> =
        if (pref.detailsEnabled) title to body else "Keepsake reminder" to "You have an update to review."
}
