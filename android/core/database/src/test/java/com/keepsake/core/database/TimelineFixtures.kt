package com.keepsake.core.database

import java.time.LocalDate
import java.time.ZoneId

internal val TIMELINE_ZONE: ZoneId = ZoneId.of("Europe/Berlin")

internal fun timelineEvent(
    id: String,
    date: LocalDate?,
    title: String = "Payment due",
    category: String = "PAYMENT_DUE",
    documentId: String? = null,
    startAt: Long? = null,
    verification: String = "MACHINE",
    completedAt: Long? = null,
    dismissedAt: Long? = null,
) = EventEntity(
    id = id,
    documentId = documentId,
    entityId = null,
    title = title,
    description = null,
    eventDate = date,
    startAt = startAt,
    location = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
    eventType = "PAYMENT_DUE",
    confidence = "HIGH",
    verificationStatus = verification,
    category = category,
    allDay = date != null,
    completedAt = completedAt,
    dismissedAt = dismissedAt,
)

internal fun eventLink(eventId: String, documentId: String) = EventDocumentEntity(
    eventId = eventId,
    documentId = documentId,
    role = "PRIMARY",
    createdAt = 1_000L,
)

internal fun reminderEntity(
    id: String,
    eventId: String,
    triggerAt: Long,
    state: String = "SCHEDULED",
    enabled: Boolean = true,
) = ReminderEntity(
    id = id,
    eventId = eventId,
    triggerAt = triggerAt,
    type = "LEAD_7_DAYS",
    enabled = enabled,
    state = state,
    notificationId = id.hashCode() and 0x7fffffff,
    createdAt = 1_000L,
    lastScheduledAt = null,
    deliveredAt = null,
    failureReason = null,
    updatedAt = 1_000L,
)
