package com.keepsake.server.persistence.entities

import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.entities.EntityRecord
import com.keepsake.server.domain.entities.EntityRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "entities")
class EntityJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var kind: String = EntityKind.GENERIC.name,
    @Column(name = "canonical_name", nullable = false) var canonicalName: String = "",
    @Column(name = "normalized_name", nullable = false) var normalizedName: String = "",
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") var aliases: List<String> = emptyList(),
    @Column(nullable = false) var confidence: Float = 1f,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
    @Column(nullable = false) var version: Long = 0,
)

interface EntityJpaRepository : JpaRepository<EntityJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): EntityJpaEntity?

    fun findByOwnerIdAndKindAndNormalizedNameAndDeletedAtIsNull(
        ownerId: UUID,
        kind: String,
        normalizedName: String,
    ): EntityJpaEntity?

    fun findAllByOwnerIdAndDeletedAtIsNull(ownerId: UUID, pageable: PageRequest): org.springframework.data.domain.Page<EntityJpaEntity>
}

@Component
class JpaEntityRepository(private val rows: EntityJpaRepository) : EntityRepository {

    override fun findById(ownerId: UUID, id: UUID): EntityRecord? =
        rows.findByIdAndOwnerId(id, ownerId)?.takeIf { it.deletedAt == null }?.toDomain()

    override fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String): EntityRecord? =
        rows.findByOwnerIdAndKindAndNormalizedNameAndDeletedAtIsNull(ownerId, kind.name, normalizedName)?.toDomain()

    override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EntityRecord> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
        val result = rows.findAllByOwnerIdAndDeletedAtIsNull(ownerId, pageable)
        return PageResult(result.content.map { it.toDomain() }, page, size, result.totalElements)
    }

    override fun save(entity: EntityRecord): EntityRecord = rows.save(entity.toEntity()).toDomain()

    override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
        val row = rows.findByIdAndOwnerId(id, ownerId) ?: return false
        if (row.deletedAt == null) {
            row.deletedAt = at
            row.updatedAt = at
            rows.save(row)
        }
        return true
    }
}

private fun EntityJpaEntity.toDomain() = EntityRecord(
    id = id,
    ownerId = ownerId,
    kind = EntityKind.valueOf(kind),
    canonicalName = canonicalName,
    normalizedName = normalizedName,
    aliases = aliases.toList(),
    confidence = confidence,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)

private fun EntityRecord.toEntity() = EntityJpaEntity(
    id = id,
    ownerId = ownerId,
    kind = kind.name,
    canonicalName = canonicalName,
    normalizedName = normalizedName,
    aliases = aliases.toList(),
    confidence = confidence,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)
