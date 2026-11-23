package com.keepsake.domain.timeline

import java.time.Instant

/** The lead time a reminder represents. [CUSTOM] covers any other configured day count. */
enum class ReminderType { LEAD_30_DAYS, LEAD_14_DAYS, LEAD_7_DAYS, LEAD_1_DAY, AT_TIME, CUSTOM }

/** Delivery state of one reminder. Only [SCHEDULED] work should exist on the device. */
enum class ReminderState { SCHEDULED, DELIVERED, CANCELLED, FAILED }

/**
 * A reminder persisted for one event. Several reminders may exist per event. State is
 * stored locally so a reboot, a time zone change or a failed delivery can be reconciled
 * against what the operating system actually holds.
 */
data class Reminder(
    val id: String,
    val eventId: String,
    val triggerAt: Instant,
    val type: ReminderType,
    val enabled: Boolean = true,
    val state: ReminderState = ReminderState.SCHEDULED,
    val notificationId: Int,
    val createdAt: Long,
    val lastScheduledAt: Long? = null,
    val deliveredAt: Long? = null,
    val failureReason: String? = null,
) {
    init {
        require(id.isNotBlank()) { "reminder id must not be blank" }
        require(eventId.isNotBlank()) { "event id must not be blank" }
    }

    val isPending: Boolean get() = enabled && state == ReminderState.SCHEDULED
}

/** A reminder the planner computed but the database has not stored yet. */
data class ReminderPlan(
    val id: String,
    val eventId: String,
    val triggerAt: Instant,
    val type: ReminderType,
    val leadDays: Int,
) {
    fun toReminder(createdAt: Long) = Reminder(
        id = id,
        eventId = eventId,
        triggerAt = triggerAt,
        type = type,
        notificationId = notificationId(id),
        createdAt = createdAt,
    )

    companion object {
        /** A stable positive id derived from the reminder id, so it survives a rebuild. */
        fun notificationId(id: String): Int = id.hashCode() and 0x7fffffff
    }
}
