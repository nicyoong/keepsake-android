package com.keepsake.server.persistence.documents

import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JpaDocumentRepositoryWriteTest {
    private val rows = mockk<DocumentJpaRepository>()
    private val repository = JpaDocumentRepository(rows)
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val row = DocumentJpaEntity(id = id, ownerId = owner, createdAt = now)

    @Test
    fun `save maps the domain to a row`() {
        every { rows.save(any()) } answers { firstArg() }
        val saved = repository.save(
            DocumentMetadata(
                id = id,
                ownerId = owner,
                clientId = null,
                title = "Lease",
                originalFilename = "lease.pdf",
                mimeType = "application/pdf",
                fileSize = 10,
                documentType = DocumentType.PDF,
                creationDate = null,
                lastModifiedAt = null,
                processingStatus = ProcessingStatus.QUEUED,
                tags = emptyList(),
                createdAt = now,
                updatedAt = now,
            ),
        )
        assertEquals(DocumentType.PDF, saved.documentType)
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

    @Test
    fun `softDelete keeps an existing timestamp`() {
        val earlier = now.minusSeconds(60)
        val deleted = row.also { it.deletedAt = earlier }
        every { rows.findByIdAndOwnerId(id, owner) } returns deleted
        assertTrue(repository.softDelete(owner, id, now))
        assertEquals(earlier, deleted.deletedAt)
    }
}
