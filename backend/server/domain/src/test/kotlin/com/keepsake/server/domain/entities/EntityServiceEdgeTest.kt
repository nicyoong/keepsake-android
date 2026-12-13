package com.keepsake.server.domain.entities

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class EntityServiceEdgeTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()

    private class FakeEntities : EntityRepository {
        val rows = linkedMapOf<UUID, EntityRecord>()
        override fun findById(ownerId: UUID, id: UUID) = rows[id]?.takeIf { it.ownerId == ownerId && it.deletedAt == null }
        override fun findByNormalizedName(ownerId: UUID, kind: EntityKind, normalizedName: String) =
            rows.values.firstOrNull { it.ownerId == ownerId && it.kind == kind && it.normalizedName == normalizedName && it.deletedAt == null }
        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EntityRecord> {
            val all = rows.values.filter { it.ownerId == ownerId && it.deletedAt == null }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }
        override fun save(entity: EntityRecord): EntityRecord { rows[entity.id] = entity; return entity }
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
            val row = rows[id]?.takeIf { it.ownerId == ownerId } ?: return false
            rows[id] = row.copy(deletedAt = row.deletedAt ?: at, updatedAt = at); return true
        }
    }

    @Test
    fun `aliases above the limit are rejected`() {
        val aliases = (1..33).map { "alias $it" }
        val command = CreateEntityCommand(EntityKind.PERSON, "Person", aliases, 1f)

        assertThrows(BadRequestException::class.java) {
            EntityService(FakeEntities()).create(owner, command, now)
        }
    }

    @Test
    fun `an alias above two hundred characters is rejected`() {
        val command = CreateEntityCommand(EntityKind.PERSON, "Person", listOf("x".repeat(201)), 1f)

        assertThrows(BadRequestException::class.java) {
            EntityService(FakeEntities()).create(owner, command, now)
        }
    }

    @Test
    fun `update normalizes aliases and preserves unchanged fields`() {
        val service = EntityService(FakeEntities())
        val created = service.create(
            owner,
            CreateEntityCommand(EntityKind.ORG, "Acme", listOf("acme"), 0.8f),
            now,
        )

        val updated = service.update(
            owner,
            created.id,
            UpdateEntityCommand(null, null, listOf("  ACME ", ""), 0.5f),
            now.plusSeconds(1),
        )

        assertEquals(listOf("ACME"), updated.aliases)
        assertEquals("Acme", updated.canonicalName)
        assertEquals(0.5f, updated.confidence)
        assertEquals(created.version + 1, updated.version)
    }

    @Test
    fun `update keeps the existing confidence when the command omits it`() {
        val service = EntityService(FakeEntities())
        val created = service.create(
            owner,
            CreateEntityCommand(EntityKind.PERSON, "Jo", emptyList(), 0.7f),
            now,
        )

        val updated = service.update(owner, created.id, UpdateEntityCommand(null, "Jo", null, null), now.plusSeconds(1))

        assertEquals(0.7f, updated.confidence)
    }

    @Test
    fun `page and size bounds are validated`() {
        val service = EntityService(FakeEntities())
        assertThrows(BadRequestException::class.java) { service.list(owner, -1, 10) }
        assertThrows(BadRequestException::class.java) { service.list(owner, 0, 0) }
        assertThrows(BadRequestException::class.java) { service.list(owner, 0, 101) }
    }

    @Test
    fun `an out of range confidence update is rejected`() {
        val service = EntityService(FakeEntities())
        val created = service.create(owner, CreateEntityCommand(EntityKind.ORG, "Acme", emptyList(), 1f), now)
        assertThrows(BadRequestException::class.java) { service.update(owner, created.id, UpdateEntityCommand(null, null, null, 1.5f), now.plusSeconds(1)) }    }
}
