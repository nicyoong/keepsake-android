package com.keepsake.core.database

import com.keepsake.core.model.EntityKind
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.RecognizedEntity

internal fun RecognizedEntity.recordId(): String = "${kind.name.lowercase()}:$normalizedName"

internal fun RecognizedEntity.toRecord(existing: EntityRecord?, at: Long): EntityRecord =
    existing ?: EntityRecord(
        id = recordId(),
        entityType = kind.name,
        normalizedName = normalizedName,
        canonicalName = surface,
        aliases = "[]",
        confidence = confidence.toScore(),
        metadata = null,
        createdAt = at,
        updatedAt = at,
        deletedAt = null,
        syncStatus = "LOCAL",
        version = 1L,
    )

internal fun Confidence.toScore(): Float = when (this) {
    Confidence.HIGH -> 0.9f
    Confidence.MEDIUM -> 0.65f
    Confidence.LOW -> 0.4f
    Confidence.UNVERIFIED -> 0.2f
}

internal fun scoreToConfidence(score: Float): Confidence = when {
    score >= 0.8f -> Confidence.HIGH
    score >= 0.5f -> Confidence.MEDIUM
    score > 0f -> Confidence.LOW
    else -> Confidence.UNVERIFIED
}

internal fun EntityRecord.toDomain(mentions: Int = 1) = RecognizedEntity(
    kind = EntityKind.entries.firstOrNull { it.name == entityType } ?: EntityKind.GENERIC,
    surface = canonicalName,
    normalizedName = normalizedName,
    mentions = mentions,
    confidence = scoreToConfidence(confidence),
)
