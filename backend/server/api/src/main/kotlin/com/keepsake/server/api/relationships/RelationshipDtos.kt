package com.keepsake.server.api.relationships

import com.keepsake.server.domain.relationships.CreateRelationshipCommand
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipRecord
import com.keepsake.server.domain.relationships.RelationshipType
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import java.time.Instant
import java.util.UUID

/** Direction is explicit: the source and target fields are always both present. */
data class CreateRelationshipRequest(
    @field:NotNull val sourceType: NodeType,
    @field:NotNull val sourceId: UUID,
    @field:NotNull val targetType: NodeType,
    @field:NotNull val targetId: UUID,
    @field:NotNull val relationshipType: RelationshipType,
    @field:DecimalMin("0.0") @field:DecimalMax("1.0") val confidence: Float? = null,
    val documentId: UUID? = null,
) {
    fun toCommand() = CreateRelationshipCommand(
        sourceType = sourceType,
        sourceId = sourceId,
        targetType = targetType,
        targetId = targetId,
        relationshipType = relationshipType,
        confidence = confidence,
        documentId = documentId,
    )
}

data class RelationshipResponse(
    val id: UUID,
    val sourceType: NodeType,
    val sourceId: UUID,
    val targetType: NodeType,
    val targetId: UUID,
    val relationshipType: RelationshipType,
    val confidence: Float,
    val documentId: UUID?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long,
) {
    companion object {
        fun from(relationship: RelationshipRecord) = RelationshipResponse(
            id = relationship.id,
            sourceType = relationship.sourceType,
            sourceId = relationship.sourceId,
            targetType = relationship.targetType,
            targetId = relationship.targetId,
            relationshipType = relationship.relationshipType,
            confidence = relationship.confidence,
            documentId = relationship.documentId,
            createdAt = relationship.createdAt,
            updatedAt = relationship.updatedAt,
            version = relationship.version,
        )
    }
}
