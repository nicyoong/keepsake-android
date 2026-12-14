package com.keepsake.server.api.storage

import com.keepsake.server.domain.storage.DocumentState
import com.keepsake.server.domain.storage.DocumentVersion
import com.keepsake.server.domain.storage.UploadPart
import com.keepsake.server.domain.storage.UploadSession
import com.keepsake.server.domain.storage.UploadSessionView
import com.keepsake.server.domain.storage.UploadState
import java.time.Instant
import java.util.UUID

object StorageApiFixtures {
    val owner: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
    val now: Instant = Instant.parse("2026-01-01T10:00:00Z")
    val sha: String = "a".repeat(64)

    fun session(
        id: UUID = UUID.randomUUID(),
        documentId: UUID = UUID.randomUUID(),
        state: UploadState = UploadState.ACTIVE,
    ) = UploadSession(
        id = id, documentId = documentId, ownerId = owner, deviceId = "device-1",
        expectedSize = 10, expectedSha256 = sha, mimeType = "application/pdf",
        originalFilename = "lease.pdf", partSize = 5, expectedParts = 2, state = state,
        objectKey = "objects/$id", providerUploadId = "p1", storageProvider = "file",
        encryptionAlgorithm = "AES-256-GCM", createdAt = now, updatedAt = now,
        expiresAt = now.plusSeconds(60),
    )

    fun version(
        documentId: UUID = UUID.randomUUID(),
        state: DocumentState = DocumentState.AVAILABLE,
    ) = DocumentVersion(
        id = UUID.randomUUID(), documentId = documentId, ownerId = owner, versionNumber = 1,
        objectKey = "objects/key", storageProvider = "file", originalFilename = "lease.pdf",
        mimeType = "application/pdf", fileSize = 10, sha256 = sha,
        encryptionAlgorithm = "AES-256-GCM", state = state, deviceId = "device-1", createdAt = now,
    )

    fun view(
        session: UploadSession = session(),
        parts: List<UploadPart> = listOf(UploadPart(1, 5, 5, sha, "etag-1", now)),
    ) = UploadSessionView(session, parts, nextPartNumber = 2, uploadedBytes = 5)
}
