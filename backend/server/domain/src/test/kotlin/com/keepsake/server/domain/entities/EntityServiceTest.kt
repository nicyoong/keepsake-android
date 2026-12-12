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
                it.ownerId == ownerId && it.kind == kind && it.normalizedName == normalizedName && it.deletedAt == null
            }

        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EntityRecord> {
            val all = rows.values.filter { it.ownerId == ownerId && it.deletedAt == null }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }

        override fun save(entity: EntityRecord): EntityRecord {
            rows[entity.id] = entity
            return entity
        }

        override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
            val row = rows[id]?.takeIf { it.ownerId == ownerId } ?: return false
            rows[id] = row.copy(deletedAt = row.deletedAt ?: at, updatedAt = at)
            return true
        }
    }

    private fun command(name: String = "Acme Ltd") = CreateEntityCommand(
        kind = EntityKind.ORG,
        canonicalName = name,
        aliases = listOf("ACME", "acme"),
        confidence = 0.9f,
    )

    @Test
    fun normalizeFoldsCaseDiacriticsAndWhitespace() {
        assertEquals("jose garcia", EntityService.normalize("  José   Garcia "))
    }

    @Test
    fun createNormalizesTheNameAndDeduplicatesAliases() {
        val service = EntityService(FakeEntities())
        val entity = service.create(owner, command("  Acme  Ltd "), now)
        assertEquals("acme ltd", entity.normalizedName)
        assertEquals(listOf("ACME"), entity.aliases)
    }

    @Test
    fun sameKindAndNormalizedNameConflictButAnotherKindDoesNot() {
        val service = EntityService(FakeEntities())
        service.create(owner, command(), now)
        assertThrows(ConflictException::class.java) { service.create(owner, command("ACME LTD"), now) }
        val other = service.create(owner, command().copy(kind = EntityKind.PERSON), now)
        assertEquals(EntityKind.PERSON, other.kind)
    }

    @Test
    fun anotherOwnerCannotReadOrUpdateTheEntity() {
        val service = EntityService(FakeEntities())
        val created = service.create(owner, command(), now)
        val stranger = UUID.randomUUID()
        assertThrows(NotFoundException::class.java) { service.get(stranger, created.id) }
        assertThrows(NotFoundException::class.java) {
            service.update(stranger, created.id, UpdateEntityCommand(null, "Other", null, null), now)
        }
    }

    @Test
    fun updateToAnExistingNameConflicts() {
        val service = EntityService(FakeEntities())
        service.create(owner, command("Acme"), now)
        val second = service.create(owner, command("Beta"), now)
        assertThrows(ConflictException::class.java) {
            service.update(owner, second.id, UpdateEntityCommand(null, "acme", null, null), now)
        }
    }

    @Test
    fun invalidConfidenceAndBlankNameAreRejected() {
        val service = EntityService(FakeEntities())
        assertThrows(BadRequestException::class.java) { service.create(owner, command().copy(confidence = 2f), now) }
        assertThrows(BadRequestException::class.java) { service.create(owner, command().copy(canonicalName = " "), now) }
    }

    @Test
    fun archiveHidesTheEntity() {
        val service = EntityService(FakeEntities())
        val created = service.create(owner, command(), now)
        assertTrue(service.archive(owner, created.id, now))
        assertThrows(NotFoundException::class.java) { service.get(owner, created.id) }
    }
}
