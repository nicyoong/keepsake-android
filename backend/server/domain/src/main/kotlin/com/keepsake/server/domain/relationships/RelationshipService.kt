package com.keepsake.server.domain.relationships

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.entities.EntityRepository
import com.keepsake.server.domain.events.EventRepository
import java.time.Instant
import java.util.UUID

data class CreateRelationshipCommand(
    val sourceType: NodeType,
    val sourceId: UUID,
    val targetType: NodeType,
    val targetId: UUID,
    val relationshipType: RelationshipType,
    val confidence: Float?,
    val documentId: UUID?,
)

class RelationshipService(
    private val relationships: RelationshipRepository,
    private val documents: DocumentRepository,
    private val entities: EntityRepository,
    private val events: EventRepository,
) {

    fun create(ownerId: UUID, command: CreateRelationshipCommand, now: Instant = Instant.now()): RelationshipRecord {
        if (command.sourceType == command.targetType && command.sourceId == command.targetId) {
            throw BadRequestException("VALIDATION_FAILED", "A relationship cannot point at itself")
        }
        val confidence = command.confidence ?: 1f
        if (confidence !in 0f..1f) {
            throw BadRequestException("VALIDATION_FAILED", "Confidence must be between 0 and 1")
        }
        requireOwned(ownerId, command.sourceType, command.sourceId)
        requireOwned(ownerId, command.targetType, command.targetId)
        val documentId = command.documentId?.also { requireOwned(ownerId, NodeType.DOCUMENT, it) }
        if (command.relationshipType == RelationshipType.RELATED_TO && command.sourceId == command.targetId) {
            throw ConflictException("RELATIONSHIP_EXISTS", "A relationship already exists")
        }
        val relationship = RelationshipRecord(
            id = UUID.randomUUID(),
            ownerId = ownerId,
            sourceType = command.sourceType,
            sourceId = command.sourceId,
            targetType = command.targetType,
            targetId = command.targetId,
            relationshipType = command.relationshipType,
            confidence = confidence,
            documentId = documentId,
            createdAt = now,
            updatedAt = now,
        )
        return relationships.save(relationship)
    }

    fun get(ownerId: UUID, id: UUID): RelationshipRecord =
        relationships.findById(ownerId, id)
            ?: throw NotFoundException("RELATIONSHIP_NOT_FOUND", "Relationship not found")

    fun list(ownerId: UUID, page: Int, size: Int): PageResult<RelationshipRecord> {
        if (page < 0) throw BadRequestException("VALIDATION_FAILED", "Page must not be negative")
        if (size !in 1..100) throw BadRequestException("VALIDATION_FAILED", "Size must be between 1 and 100")
        return relationships.findAll(ownerId, page, size)
    }

    fun delete(ownerId: UUID, id: UUID): Boolean {
        get(ownerId, id)
        return relationships.delete(ownerId, id)
    }

    /**
     * Both endpoints must belong to the caller. A missing endpoint and another user's
     * endpoint get the same answer, so the response does not disclose foreign ids.
     */
    private fun requireOwned(ownerId: UUID, type: NodeType, id: UUID) {
        val owned = when (type) {
            NodeType.DOCUMENT -> documents.findById(ownerId, id) != null
            NodeType.ENTITY -> entities.findById(ownerId, id) != null
            NodeType.EVENT -> events.findById(ownerId, id) != null
        }
        if (!owned) {
            throw ForbiddenException(
                "RELATIONSHIP_ENDPOINT_NOT_OWNED",
                "Both relationship endpoints must be records you own",
            )
        }
    }
}
