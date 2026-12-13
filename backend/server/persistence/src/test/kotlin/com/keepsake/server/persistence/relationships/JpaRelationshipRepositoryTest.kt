package com.keepsake.server.persistence.relationships

import com.keepsake.server.common.ConflictException
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipRecord
import com.keepsake.server.domain.relationships.RelationshipType
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageImpl

class JpaRelationshipRepositoryTest {
    private val rows = mockk<RelationshipJpaRepository>()
    private val repository = JpaRelationshipRepository(rows)
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val source = UUID.randomUUID()
    private val target = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val row = RelationshipJpaEntity(
        id = id,
        ownerId = owner,
        sourceType = NodeType.DOCUMENT.name,
        sourceId = source,
        targetType = NodeType.ENTITY.name,
        targetId = target,
        relationshipType = RelationshipType.REFERENCES.name,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `findById maps a live row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        val record = repository.findById(owner, id)!!
        assertEquals(NodeType.DOCUMENT, record.sourceType)
        assertEquals(RelationshipType.REFERENCES, record.relationshipType)
    }

    @Test
    fun `findById hides a deleted row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row.also { it.deletedAt = now }
        assertNull(repository.findById(owner, id))
    }
    @Test
    fun `findAll returns a page and its total`() {
        every { rows.findAllByOwnerIdAndDeletedAtIsNull(owner, any()) } returns PageImpl(listOf(row))
        val page = repository.findAll(owner, page = 0, size = 20)
        assertEquals(1, page.items.size)
        assertEquals(1L, page.total)
    }

    private fun record() = RelationshipRecord(
        id = id,
        ownerId = owner,
        sourceType = NodeType.DOCUMENT,
        sourceId = source,
        targetType = NodeType.ENTITY,
        targetId = target,
        relationshipType = RelationshipType.REFERENCES,
        confidence = 1f,
        documentId = null,
        createdAt = now,
        updatedAt = now,
    )
    @Test
    fun `save maps the domain to a row`() {
        every { rows.saveAndFlush(any()) } answers { firstArg() }
        assertEquals(NodeType.DOCUMENT, repository.save(record()).sourceType)
    }

    @Test
    fun `save turns a duplicate edge into a conflict`() {
        every { rows.saveAndFlush(any()) } throws DataIntegrityViolationException("duplicate")
        val error = assertThrows(ConflictException::class.java) { repository.save(record()) }
        assertEquals("RELATIONSHIP_EXISTS", error.code)
    }

    @Test
    fun `delete marks a live row and reports true`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        every { rows.save(row) } returns row
        assertTrue(repository.delete(owner, id))
    }

    @Test
    fun `delete returns false for a missing row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns null
        assertFalse(repository.delete(owner, id))
    }
}
