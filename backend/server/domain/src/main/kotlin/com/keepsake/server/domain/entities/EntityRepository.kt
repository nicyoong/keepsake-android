package com.keepsake.server.domain.entities

import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID

interface EntityRepository {
    fun findById(ownerId: UUID, id: UUID): EntityRecord?

    fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String): EntityRecord?

    fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EntityRecord>

    fun save(entity: EntityRecord): EntityRecord

    fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean
}
