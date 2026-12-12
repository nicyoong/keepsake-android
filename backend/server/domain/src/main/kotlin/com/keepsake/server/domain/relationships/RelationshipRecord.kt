package com.keepsake.server.domain.relationships

import java.time.Instant
import java.util.UUID

/** The three record kinds a relationship endpoint can name. */
enum class NodeType { DOCUMENT, ENTITY, EVENT }

/**
 * Relationship vocabulary, matching `GraphRelationshipType` in the Android domain by
 * name. Direction is always stored; a symmetric type is still an ordered pair.
 */
enum class RelationshipType {
    OWNED_BY,
    ISSUED_BY,
    ISSUED_TO,
    BELONGS_TO,
    EMPLOYED_BY,
    LOCATED_AT,
    REFERENCES,
    ASSOCIATED_WITH,
    PARTICIPATED_IN,
    RELATED_TO,
    EXPIRES_ON,
    REPLACES,
    SUPERSEDES,
    PURCHASED_FROM,
    COVERED_BY,
}

/** One directed edge between two owned records, with an optional source document. */
data class RelationshipRecord(
    val id: UUID,
    val ownerId: UUID,
    val sourceType: NodeType,
    val sourceId: UUID,
    val targetType: NodeType,
    val targetId: UUID,
    val relationshipType: RelationshipType,
    val confidence: Float,
    val documentId: UUID?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
) {
    val isDeleted: Boolean get() = deletedAt != null
}
