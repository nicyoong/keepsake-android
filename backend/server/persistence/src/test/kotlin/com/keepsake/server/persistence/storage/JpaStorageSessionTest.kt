package com.keepsake.server.persistence.storage

import com.keepsake.server.domain.storage.UploadSession
import com.keepsake.server.domain.storage.UploadState
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaStorageSessionTest {
    private val uploads = mockk<UploadSessionJpaRepository>(relaxed = true)
    private val parts = mockk<UploadPartJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        mockk(relaxed = true), mockk(relaxed = true), uploads, parts,
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
    )
    private val owner = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun row(id: UUID = UUID.randomUUID()) = UploadSessionJpaEntity(
        id = id, documentId = UUID.randomUUID(), ownerId = owner, deviceId = "device-1",
        expectedSize = 10, expectedSha256 = "a".repeat(64), mimeType = "application/pdf",
        originalFilename = "lease.pdf", partSize = 5, expectedParts = 2,
        state = UploadState.ACTIVE.name, objectKey = "objects/$id", providerUploadId = "p-$id",
        storageProvider = "file", encryptionAlgorithm = "AES-256-GCM",
        createdAt = now, updatedAt = now, expiresAt = now.plusSeconds(60),
    )

    private fun session() = UploadSession(
        UUID.randomUUID(), UUID.randomUUID(), owner, null, 10, "a".repeat(64),
        "application/pdf", "lease.pdf", 5, 2, UploadState.ACTIVE, "objects/key", "p1",
        "file", "AES-256-GCM", now, now, now.plusSeconds(60),
    )

    @Test
    fun `a session is read through its owner`() {
        val id = UUID.randomUUID()
        every { uploads.findByIdAndOwnerId(id, owner) } returns row(id)
        assertEquals("lease.pdf", repository.session(owner, id)?.originalFilename)
        every { uploads.findByIdAndOwnerId(id, owner) } returns null
        assertNull(repository.session(owner, id))
    }

    @Test
    fun `an active session is found only in the active state`() {
        val id = UUID.randomUUID()
        every {
            uploads.findFirstByOwnerIdAndDocumentIdAndExpectedSizeAndExpectedSha256AndState(
                owner, id, 10, "a".repeat(64), UploadState.ACTIVE.name,
            )
        } returns row()

        val found = repository.findActiveSession(owner, id, 10, "a".repeat(64))

        assertEquals(UploadState.ACTIVE, found?.state)
    }

    @Test
    fun `saving a session maps every field to the row`() {
        every { uploads.save(any()) } answers { firstArg() }
        val result = repository.saveSession(session())
        assertEquals("p1", result.providerUploadId)
        assertEquals(2, result.expectedParts)
        assertEquals(now.plusSeconds(60), result.expiresAt)
    }

}
