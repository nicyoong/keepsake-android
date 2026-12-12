package com.keepsake.server.domain.relationships

import com.keepsake.server.common.PageResult
import java.util.UUID

interface RelationshipRepository {
    fun findById(ownerId: UUID, id: UUID): RelationshipRecord?

    fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<RelationshipRecord>

    fun save(relationship: RelationshipRecord): RelationshipRecord

    fun delete(ownerId: UUID, id: UUID): Boolean
}
