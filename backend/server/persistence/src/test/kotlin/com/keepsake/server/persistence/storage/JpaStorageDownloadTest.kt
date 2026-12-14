package com.keepsake.server.persistence.storage

import com.keepsake.server.domain.storage.DownloadSession
import com.keepsake.server.domain.storage.UploadState
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionStatus

class JpaStorageDownloadTest {
    private val uploads = mockk<UploadSessionJpaRepository>(relaxed = true)
    private val downloads = mockk<DownloadSessionJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        mockk(relaxed = true), mockk(relaxed = true), uploads, mockk(relaxed = true),
        downloads, mockk(relaxed = true), mockk(relaxed = true),
    )
    private val owner = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    @Test
    fun `a download session round trips through its row`() {
        val id = UUID.randomUUID()
        val session = DownloadSession(
            id, UUID.randomUUID(), owner, UUID.randomUUID(), "device-1", now, now.plusSeconds(300),
        )
        every { downloads.save(any()) } answers { firstArg() }
        every { downloads.findByIdAndOwnerId(id, owner) } returns DownloadSessionJpaEntity(
            id, session.documentId, owner, session.versionId, "device-1", now, session.expiresAt,
        )
        repository.saveDownloadSession(session)
        verify { downloads.save(any()) }
        assertEquals(session.versionId, repository.downloadSession(owner, id)?.versionId)
        every { downloads.findByIdAndOwnerId(id, owner) } returns null
        assertNull(repository.downloadSession(owner, id))
    }

    @Test
    fun `expired downloads are deleted and counted`() {
        every { downloads.deleteByExpiresAtBefore(now) } returns 3L
        assertEquals(3, repository.deleteDownloadSessionsBefore(now))
    }

    @Test
    fun `sessions are queried by state name`() {
        val captured = slot<String>()
        every { uploads.findAllByState(capture(captured)) } returns listOf(
            UploadSessionJpaEntity(id = UUID.randomUUID(), ownerId = owner, state = UploadState.ACTIVE.name),
        )
        val sessions = repository.sessionsInState(UploadState.ACTIVE)
        assertEquals("ACTIVE", captured.captured)
        assertEquals(1, sessions.size)
        assertEquals(UploadState.ACTIVE, sessions.single().state)
    }

    @Test
    fun `the transaction wrapper commits a value`() {
        val manager = mockk<PlatformTransactionManager>()
        val status = mockk<TransactionStatus>()
        every { manager.getTransaction(any()) } returns status
        every { manager.commit(status) } answers { Unit }
        assertEquals(42, JpaStorageTransactions(manager).run { 42 })
        verify { manager.commit(status) }
    }

    @Test
    fun `the transaction wrapper rolls back a failure`() {
        val manager = mockk<PlatformTransactionManager>()
        val status = mockk<TransactionStatus>()
        every { manager.getTransaction(any()) } returns status
        every { manager.rollback(status) } answers { Unit }
        assertThrows(IllegalStateException::class.java) {
            JpaStorageTransactions(manager).run { error("boom") }
        }
        verify { manager.rollback(status) }
    }
}
