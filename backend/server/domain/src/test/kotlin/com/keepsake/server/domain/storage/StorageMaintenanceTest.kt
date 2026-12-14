package com.keepsake.server.domain.storage

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StorageMaintenanceTest {
    private val repository = InMemoryStorageRepository()
    private val storage = mockk<StorageProvider>(relaxed = true)
    private val uploads = mockk<UploadService>()
    private val policy = StoragePolicy(uploadSessionTtl = Duration.ofHours(1))
    private var now = Instant.parse("2026-01-01T10:00:00Z")
    private val maintenance = StorageMaintenance(repository, storage, uploads, policy) { now }
    private val owner = UUID.randomUUID()

    private fun session(
        id: UUID = UUID.randomUUID(),
        state: UploadState,
        expiresAt: Instant = now.plusSeconds(3600),
    ) = UploadSession(
        id = id, documentId = UUID.randomUUID(), ownerId = owner, deviceId = null,
        expectedSize = 10, expectedSha256 = "a".repeat(64), mimeType = "application/pdf",
        originalFilename = "lease.pdf", partSize = 5, expectedParts = 2, state = state,
        objectKey = "objects/$id", providerUploadId = "p-$id", storageProvider = "file",
        encryptionAlgorithm = "AES-256-GCM", createdAt = now, updatedAt = now, expiresAt = expiresAt,
    )

    @Test
    fun `an expired active session is aborted, released and marked expired`() {
        val expired = session(state = UploadState.ACTIVE, expiresAt = now.minusSeconds(1))
        repository.saveSession(expired)
        repository.reserve(owner, expired.id, 10, 100, now)

        val report = maintenance.run()

        assertEquals(1, report.expiredSessions)
        assertEquals(UploadState.EXPIRED, repository.session(owner, expired.id)?.state)
        verify { storage.cancelMultipart("p-${expired.id}", "objects/${expired.id}") }
        verify { storage.delete("objects/${expired.id}") }
    }

    @Test
    fun `a live session is left alone`() {
        val active = session(state = UploadState.ACTIVE, expiresAt = now.plusSeconds(60))
        repository.saveSession(active)
        repository.saveDownloadSession(
            DownloadSession(
                UUID.randomUUID(), UUID.randomUUID(), owner, UUID.randomUUID(), null,
                now.minusSeconds(900), now.minusSeconds(300),
            ),
        )

        val report = maintenance.run()

        assertEquals(0, report.expiredSessions)
        assertEquals(1, report.expiredDownloads)
        assertEquals(UploadState.ACTIVE, repository.session(owner, active.id)?.state)
    }

    @Test
    fun `a verifying session is completed again and a failure is only counted`() {
        val reconciled = session(state = UploadState.VERIFYING)
        val failing = session(state = UploadState.VERIFYING)
        repository.saveSession(reconciled)
        repository.saveSession(failing)
        every { uploads.complete(owner, reconciled.id) } returns DocumentVersion(
            UUID.randomUUID(), reconciled.documentId, owner, 1, "key", "file", "lease.pdf",
            "application/pdf", 10, "a".repeat(64), "AES-256-GCM", DocumentState.AVAILABLE,
            null, now,
        )
        every { uploads.complete(owner, failing.id) } throws IllegalStateException("corrupt")

        val report = maintenance.run()

        assertEquals(1, report.reconciledSessions)
        assertEquals(1, report.failedReconciliations)
    }

    @Test
    fun `stale sessions are counted, never deleted`() {
        repository.saveSession(session(state = UploadState.ACTIVE, expiresAt = now.minusSeconds(7200)))
        repository.saveSession(session(state = UploadState.ACTIVE, expiresAt = now.minusSeconds(60)))
        assertEquals(1, maintenance.staleSessions())
    }
}
