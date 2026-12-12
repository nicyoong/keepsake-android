package com.keepsake.server.persistence.sync

import com.keepsake.server.persistence.documents.DocumentJpaEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DocumentSyncMapperTest {

    @Test
    fun `a document keeps its metadata and date only creation date`() {
        val row = DocumentJpaEntity(
            id = UUID.randomUUID(), ownerId = UUID.randomUUID(), clientId = "doc-1",
            title = "Lease", originalFilename = "lease.pdf", mimeType = "application/pdf",
            fileSize = 2048, documentType = "PDF", creationDate = LocalDate.parse("2026-01-02"),
            processingStatus = "READY", tags = listOf("home", "rent"), version = 4,
        )
        val payload = DocumentSyncMapper.payload(row)
        assertEquals("2026-01-02", payload["creationDate"])
        assertEquals("home\nrent", payload["tags"])
        val target = DocumentJpaEntity(id = row.id, ownerId = row.ownerId)
        DocumentSyncMapper.apply(target, payload, Instant.EPOCH)
        assertEquals("Lease", target.title)
        assertEquals(2048L, target.fileSize)
        assertEquals(listOf("home", "rent"), target.tags)
    }
}
