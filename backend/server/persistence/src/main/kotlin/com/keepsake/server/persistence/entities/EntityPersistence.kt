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

