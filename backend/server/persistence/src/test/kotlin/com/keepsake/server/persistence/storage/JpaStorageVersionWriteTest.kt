package com.keepsake.server.persistence.storage

import com.keepsake.server.domain.storage.DocumentState
import com.keepsake.server.domain.storage.DocumentVersion
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaStorageVersionWriteTest {
    private val documents = mockk<StoredDocumentJpaRepository>(relaxed = true)
    private val versions = mockk<DocumentVersionJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        documents, versions, mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
    )
    private val owner = UUID.randomUUID()
    private val documentId = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun version() = DocumentVersion(
        UUID.randomUUID(), documentId, owner, 1, "objects/key", "file", "lease.pdf",
        "application/pdf", 10, "a".repeat(64), "AES-256-GCM", DocumentState.AVAILABLE,
        null, now,
    )

    private fun row(id: UUID = UUID.randomUUID()) = DocumentVersionJpaEntity(
        id = id, documentId = documentId, ownerId = owner, versionNumber = 2,
        objectKey = "objects/key", storageProvider = "file", originalFilename = "lease.pdf",
        mimeType = "application/pdf", fileSize = 10, sha256 = "a".repeat(64),
        encryptionAlgorithm = "AES-256-GCM", state = DocumentState.AVAILABLE.name,
        deviceId = "device-1", createdAt = now,
    )

    @Test
    fun `saving a version creates the stored document row`() {
        every { versions.save(any()) } returns row()
        every { documents.findById(documentId) } returns Optional.empty()
        val captured = slot<StoredDocumentJpaEntity>()
        every { documents.save(capture(captured)) } answers { firstArg() }
        val version = version()

        val result = repository.saveVersion(version)

        assertEquals("lease.pdf", result.originalFilename)
        assertEquals(version.id, captured.captured.currentVersionId)
        assertEquals(DocumentState.AVAILABLE.name, captured.captured.storageState)
    }

    @Test
    fun `saving a version updates an existing stored document row`() {
        val existing = StoredDocumentJpaEntity(documentId = documentId, ownerId = owner)
        every { versions.save(any()) } returns row()
        every { documents.findById(documentId) } returns Optional.of(existing)
        every { documents.save(any()) } answers { firstArg() }

        repository.saveVersion(version())

        assertEquals(DocumentState.AVAILABLE.name, existing.storageState)
        assertEquals(now, existing.updatedAt)
    }

    @Test
    fun `a document state is only visible to its owner`() {
        val row = StoredDocumentJpaEntity(
            documentId = documentId, ownerId = owner, storageState = DocumentState.AVAILABLE.name,
        )
        every { documents.findById(documentId) } returns Optional.of(row)
        assertEquals(DocumentState.AVAILABLE, repository.documentState(owner, documentId))
        assertNull(repository.documentState(UUID.randomUUID(), documentId))
        row.storageState = "NOT_A_STATE"
        assertNull(repository.documentState(owner, documentId))
    }

    @Test
    fun `setting a state creates the row when it is missing`() {
        val captured = slot<StoredDocumentJpaEntity>()
        every { documents.findById(documentId) } returns Optional.empty()
        every { documents.save(capture(captured)) } answers { firstArg() }

        repository.setDocumentState(owner, documentId, DocumentState.UPLOADING, now)

        assertEquals(DocumentState.UPLOADING.name, captured.captured.storageState)
    }
}
