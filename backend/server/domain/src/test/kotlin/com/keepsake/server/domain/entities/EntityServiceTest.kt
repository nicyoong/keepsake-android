package com.keepsake.server.domain.entities

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntityServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()

    private class FakeEntities : EntityRepository {
        val rows = linkedMapOf<UUID, EntityRecord>()
        override fun findById(ownerId: UUID, id: UUID): EntityRecord? =
            rows[id]?.takeIf { it.ownerId == ownerId && it.deletedAt == null }

        override fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String): EntityRecord? =
            rows.values.firstOrNull {
