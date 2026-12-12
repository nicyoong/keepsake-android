package com.keepsake.server.persistence.relationships

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipRecord
import com.keepsake.server.domain.relationships.RelationshipRepository
import com.keepsake.server.domain.relationships.RelationshipType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "relationships")
class RelationshipJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "source_type", nullable = false) var sourceType: String = NodeType.ENTITY.name,
    @Column(name = "source_id", nullable = false) var sourceId: UUID = UUID.randomUUID(),
    @Column(name = "target_type", nullable = false) var targetType: String = NodeType.ENTITY.name,
    @Column(name = "target_id", nullable = false) var targetId: UUID = UUID.randomUUID(),
    @Column(name = "relationship_type", nullable = false) var relationshipType: String = RelationshipType.RELATED_TO.name,
    @Column(nullable = false) var confidence: Float = 1f,
    @Column(name = "document_id") var documentId: UUID? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
    @Column(nullable = false) var version: Long = 0,
)

interface RelationshipJpaRepository : JpaRepository<RelationshipJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): RelationshipJpaEntity?

    fun findAllByOwnerIdAndDeletedAtIsNull(ownerId: UUID, pageable: PageRequest): org.springframework.data.domain.Page<RelationshipJpaEntity>
}

@Component
class JpaRelationshipRepository(private val rows: RelationshipJpaRepository) : RelationshipRepository {

    override fun findById(ownerId: UUID, id: UUID): RelationshipRecord? =
        rows.findByIdAndOwnerId(id, ownerId)?.takeIf { it.deletedAt == null }?.toDomain()

    override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<RelationshipRecord> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
        val result = rows.findAllByOwnerIdAndDeletedAtIsNull(ownerId, pageable)
        return PageResult(result.content.map { it.toDomain() }, page, size, result.totalElements)
    }

    override fun save(relationship: RelationshipRecord): RelationshipRecord {
        return try {
            rows.saveAndFlush(relationship.toEntity()).toDomain()
        } catch (_: DataIntegrityViolationException) {
            throw ConflictException("RELATIONSHIP_EXISTS", "This relationship already exists")
        }
    }

    override fun delete(ownerId: UUID, id: UUID): Boolean {
        val row = rows.findByIdAndOwnerId(id, ownerId) ?: return false
        if (row.deletedAt == null) {
            row.deletedAt = Instant.now()
            row.updatedAt = row.deletedAt!!
            row.version += 1
            rows.save(row)
        }
        return true
    }
}

private fun RelationshipJpaEntity.toDomain() = RelationshipRecord(
    id = id,
    ownerId = ownerId,
    sourceType = NodeType.valueOf(sourceType),
    sourceId = sourceId,
    targetType = NodeType.valueOf(targetType),
    targetId = targetId,
    relationshipType = RelationshipType.valueOf(relationshipType),
    confidence = confidence,
    documentId = documentId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)

private fun RelationshipRecord.toEntity() = RelationshipJpaEntity(
    id = id,
    ownerId = ownerId,
    sourceType = sourceType.name,
    sourceId = sourceId,
    targetType = targetType.name,
    targetId = targetId,
    relationshipType = relationshipType.name,
    confidence = confidence,
    documentId = documentId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)
