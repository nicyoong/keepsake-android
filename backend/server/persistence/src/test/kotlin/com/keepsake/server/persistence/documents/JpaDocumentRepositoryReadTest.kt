package com.keepsake.server.persistence.documents

import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageImpl

class JpaDocumentRepositoryReadTest {
    private val rows = mockk<DocumentJpaRepository>()
    private val repository = JpaDocumentRepository(rows)
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val row = DocumentJpaEntity(
        id = id,
        ownerId = owner,
        clientId = "client-1",
        title = "Lease",
        documentType = DocumentType.PDF.name,
        processingStatus = ProcessingStatus.QUEUED.name,
        tags = listOf("home", "rent"),
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `findById maps a live row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        val document = repository.findById(owner, id)!!
        assertEquals("Lease", document.title)
        assertEquals(listOf("home", "rent"), document.tags)
    }

    @Test
    fun `findById hides a deleted row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row.also { it.deletedAt = now }
        assertNull(repository.findById(owner, id))
    }

    @Test
    fun `findByClientId maps the row`() {
        every { rows.findByOwnerIdAndClientIdAndDeletedAtIsNull(owner, "client-1") } returns row
        assertEquals(id, repository.findByClientId(owner, "client-1")!!.id)
    }

    @Test
    fun `findAll returns a page and its total`() {
        every { rows.findAllByOwnerIdAndDeletedAtIsNull(owner, any()) } returns PageImpl(listOf(row))
        val page = repository.findAll(owner, page = 0, size = 20)
        assertEquals(1, page.items.size)
        assertEquals(1L, page.total)
    }
}
