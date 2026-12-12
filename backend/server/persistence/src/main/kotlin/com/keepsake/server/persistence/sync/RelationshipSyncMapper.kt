package com.keepsake.server.persistence.sync

import com.keepsake.server.persistence.relationships.RelationshipJpaEntity
import java.time.Instant
import java.util.UUID

/** Maps a directed graph edge to the sync payload and back. */
object RelationshipSyncMapper {

    fun payload(row: RelationshipJpaEntity): Map<String, String?> = mapOf(
        "sourceType" to row.sourceType,
        "sourceId" to row.sourceId.toString(),
        "targetType" to row.targetType,
        "targetId" to row.targetId.toString(),
        "relationshipType" to row.relationshipType,
        "confidence" to row.confidence.toString(),
        "documentId" to row.documentId?.toString(),
    )

    fun apply(row: RelationshipJpaEntity, payload: Map<String, String?>, now: Instant) {
        row.sourceType = payload.getValue("sourceType").orEmpty()
        row.sourceId = UUID.fromString(payload.getValue("sourceId")!!)
        row.targetType = payload.getValue("targetType").orEmpty()
        row.targetId = UUID.fromString(payload.getValue("targetId")!!)
        row.relationshipType = payload.getValue("relationshipType").orEmpty()
        row.confidence = payload["confidence"]?.toFloatOrNull() ?: 1f
        row.documentId = payload["documentId"]?.let(UUID::fromString)
        row.updatedAt = now
    }

    fun newRow(ownerId: UUID, id: UUID, now: Instant, payload: Map<String, String?>): RelationshipJpaEntity =
        RelationshipJpaEntity(id = id, ownerId = ownerId, createdAt = now).also { apply(it, payload, now) }
}
