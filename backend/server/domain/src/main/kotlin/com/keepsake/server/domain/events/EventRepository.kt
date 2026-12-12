package com.keepsake.server.domain.events

import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID

interface EventRepository {
    fun findById(ownerId: UUID, id: UUID): EventRecord?

    fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EventRecord>

    fun save(event: EventRecord): EventRecord

    fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean
}
