package com.keepsake.server.persistence.storage

import com.keepsake.server.domain.storage.DocumentState
import com.keepsake.server.domain.storage.DocumentVersion
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaStorageVersionReadTest {
    private val versions = mockk<DocumentVersionJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        mockk(relaxed = true), versions, mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
    )
    private val owner = UUID.randomUUID()
    private val documentId = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun row(id: UUID = UUID.randomUUID()) = DocumentVersionJpaEntity(
        id = id, documentId = documentId, ownerId = owner, versionNumber = 2,
        objectKey = "objects/key", storageProvider = "file", originalFilename = "lease.pdf",
        mimeType = "application/pdf", fileSize = 10, sha256 = "a".repeat(64),
        encryptionAlgorithm = "AES-256-GCM", state = DocumentState.AVAILABLE.name,
        deviceId = "device-1", createdAt = now,
    )

    @Test
    fun `versions are mapped to their domain form`() {
        val id = UUID.randomUUID()
        every { versions.findByIdAndOwnerId(id, owner) } returns row(id)
        every { versions.findTopByOwnerIdAndDocumentIdOrderByVersionNumberDesc(owner, documentId) } returns row(id)
        every { versions.findAllByOwnerIdAndDocumentIdOrderByVersionNumberAsc(owner, documentId) } returns listOf(row(id))

        assertEquals("lease.pdf", repository.versionById(owner, id)?.originalFilename)
        assertEquals(2, repository.currentVersion(owner, documentId)?.versionNumber)
        assertEquals(1, repository.versions(owner, documentId).size)
    }

    @Test
    fun `a missing version is null`() {
        every { versions.findByIdAndOwnerId(any(), any()) } returns null
        every { versions.findTopByOwnerIdAndDocumentIdOrderByVersionNumberDesc(any(), any()) } returns null
        every { versions.findAllByOwnerIdAndDocumentIdOrderByVersionNumberAsc(any(), any()) } returns emptyList()

        assertNull(repository.versionById(owner, UUID.randomUUID()))
        assertNull(repository.currentVersion(owner, documentId))
        assertEquals(emptyList<DocumentVersion>(), repository.versions(owner, documentId))
    }
}
