package com.keepsake.core.database

import com.keepsake.domain.intelligence.RecognizedEntity

/** Reuses a matching entity record and refreshes only this document's link. */
internal suspend fun publishRecognizedEntity(
    entities: EntityDao,
    links: DocumentEntityDao,
    documentId: String,
    entity: RecognizedEntity,
    at: Long,
) {
    val existing = entities.findByNormalizedName(entity.kind.name, entity.normalizedName)
    val record = entity.toRecord(existing, at)
    if (existing == null) entities.upsert(record)
    links.upsert(
        DocumentEntityRelation(
            documentId = documentId,
            entityId = record.id,
            mentionCount = entity.mentions,
            confidence = entity.confidence.toScore(),
            createdAt = at,
        ),
    )
}
