package com.keepsake.server.domain.events

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Event categories, matching `EventCategory` in the Android domain by name. */
enum class EventCategory {
    PAYMENT_DUE,
    INVOICE_ISSUED,
    CONTRACT_EFFECTIVE,
    CONTRACT_EXPIRATION,
    POLICY_RENEWAL,
    WARRANTY_EXPIRATION,
    APPOINTMENT,
    SUBSCRIPTION_RENEWAL,
    TAX_DEADLINE,
    TRAVEL_DATE,
    PURCHASE_DATE,
    DOCUMENT_ISSUED,
    CUSTOM,
}

/**
 * A dated event. A date-only event keeps [eventDate] and never becomes an instant;
 * a timed event keeps [startAt] with its [timezone]. The two shapes are exclusive.
 */
data class EventRecord(
    val id: UUID,
    val ownerId: UUID,
    val documentId: UUID?,
    val title: String,
    val description: String?,
    val category: EventCategory,
    val eventDate: LocalDate?,
    val startAt: Instant?,
    val endAt: Instant?,
    val timezone: String?,
    val allDay: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
) {
    val isDeleted: Boolean get() = deletedAt != null
}
