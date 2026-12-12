package com.keepsake.server.domain.entities

import java.time.Instant
import java.util.UUID

/** Entity kinds, matching the Android `EntityKind` names that are stable in storage. */
enum class EntityKind {
    PERSON,
    ORG,
    DATE,
    AMOUNT,
    LOCATION,
    PRODUCT,
    EVENT,
    ASSET,
    FINANCIAL_ACCOUNT,
    CUSTOM,
    GENERIC,
}

/** A normalized thing extracted from documents. [normalizedName] is the dedupe key. */
data class EntityRecord(
    val id: UUID,
    val ownerId: UUID,
    val kind: EntityKind,
    val canonicalName: String,
    val normalizedName: String,
    val aliases: List<String>,
    val confidence: Float,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
) {
    val isDeleted: Boolean get() = deletedAt != null
}
