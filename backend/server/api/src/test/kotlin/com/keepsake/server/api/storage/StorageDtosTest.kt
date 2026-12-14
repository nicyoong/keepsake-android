package com.keepsake.server.api.storage

import com.keepsake.server.domain.storage.DocumentState
import com.keepsake.server.domain.storage.DocumentVersion
import com.keepsake.server.domain.storage.StorageUsage
import com.keepsake.server.domain.storage.UploadPart
import com.keepsake.server.domain.storage.UploadSession
import com.keepsake.server.domain.storage.UploadState
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class StorageDtosTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()

    @Test
    fun `an upload session response carries progress and parts`() {
        val session = UploadSession(
            id = UUID.randomUUID(), documentId = UUID.randomUUID(), ownerId = owner,
            deviceId = "device-1", expectedSize = 10, expectedSha256 = "a".repeat(64),
            mimeType = "application/pdf", originalFilename = "lease.pdf", partSize = 5,
            expectedParts = 2, state = UploadState.ACTIVE, objectKey = "key",
            providerUploadId = "p1", storageProvider = "file", encryptionAlgorithm = "AES-256-GCM",
            createdAt = now, updatedAt = now, expiresAt = now.plusSeconds(60),
            completedVersionId = null,
        )
        val parts = listOf(UploadPart(1, 5, 5, "b".repeat(64), "etag-1", now))
        val response = UploadSessionResponse.from(session, parts, next = 2, uploaded = 5)
        assertEquals("ACTIVE", response.state)
        assertEquals(5L, response.uploadedBytes)
        assertEquals(2, response.nextPartNumber)
        assertEquals("etag-1", response.uploadedParts.single().etag)
        assertFalse(response.uploadedParts.single().alreadyStored)
        assertEquals(null, response.completedVersionId)
    }

    @Test
    fun `a version response never exposes the owner`() {
        val version = DocumentVersion(
            id = UUID.randomUUID(), documentId = UUID.randomUUID(), ownerId = owner,
            versionNumber = 2, objectKey = "key", storageProvider = "file",
            originalFilename = "lease.pdf", mimeType = "application/pdf", fileSize = 10,
            sha256 = "c".repeat(64), encryptionAlgorithm = "AES-256-GCM",
            state = DocumentState.AVAILABLE, deviceId = "device-1", createdAt = now,
        )
        val response = DocumentVersionResponse.from(version)
        assertEquals(2, response.versionNumber)
        assertEquals("AVAILABLE", response.state)
        assertEquals(version.id, response.versionId)
    }

    @Test
    fun `a usage response copies every number`() {
        val response = StorageUsageResponse.from(StorageUsage(100, 30, 20, 50))
        assertEquals(100L, response.maxBytes)
        assertEquals(30L, response.usedBytes)
        assertEquals(20L, response.reservedBytes)
        assertEquals(50L, response.availableBytes)
    }
}
