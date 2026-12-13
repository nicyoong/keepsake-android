package com.keepsake.server.persistence.entities

import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.entities.EntityRecord
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageImpl

class JpaEntityRepositoryTest {
    private val rows = mockk<EntityJpaRepository>()
    private val repository = JpaEntityRepository(rows)
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val row = EntityJpaEntity(
        id = id,
        ownerId = owner,
        kind = EntityKind.ORG.name,
        canonicalName = "Acme",
        normalizedName = "acme",
        aliases = listOf("Acme Corp"),
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `findById maps a live row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        val entity = repository.findById(owner, id)!!
        assertEquals(EntityKind.ORG, entity.kind)
        assertEquals(listOf("Acme Corp"), entity.aliases)
    }

    @Test
    fun `findById hides a deleted row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row.also { it.deletedAt = now }
        assertNull(repository.findById(owner, id))
    }

    @Test
    fun `findByNormalizedName maps the row`() {
        every {
            rows.findByOwnerIdAndKindAndNormalizedNameAndDeletedAtIsNull(owner, "ORG", "acme")
        } returns row
        assertEquals("Acme", repository.findByNormalizedName(owner, EntityKind.ORG, "acme")!!.canonicalName)
    }

    @Test
    fun `findAll returns a page and its total`() {
        every { rows.findAllByOwnerIdAndDeletedAtIsNull(owner, any()) } returns PageImpl(listOf(row))
        val page = repository.findAll(owner, page = 0, size = 20)
        assertEquals(1, page.items.size)
        assertEquals(1L, page.total)
    }

    @Test
    fun `save maps the domain to a row`() {
        every { rows.save(any()) } answers { firstArg() }
        val saved = repository.save(
            EntityRecord(
                id = id,
                ownerId = owner,
                kind = EntityKind.PERSON,
                canonicalName = "Ada",
                normalizedName = "ada",
                aliases = emptyList(),
                confidence = 0.9f,
                createdAt = now,
                updatedAt = now,
            ),
        )
        assertEquals(EntityKind.PERSON, saved.kind)
    }

    @Test
    fun `softDelete marks a live row and reports true`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        every { rows.save(row) } returns row
        assertTrue(repository.softDelete(owner, id, now))
        assertEquals(now, row.deletedAt)
    }

    @Test
    fun `softDelete returns false for a missing row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns null
        assertFalse(repository.softDelete(owner, id, now))
    }
}
