package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.ServiceUnavailableException
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceFailureTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val policy = StoragePolicy(partSize = 16, maxFileSize = 100_000, maxParts = 1000, maxQuotaBytes = 4096)
    private lateinit var storage: FlakyStorageProvider
    private lateinit var service: UploadService
    private lateinit var documentId: UUID

    @BeforeEach
    fun setUp() {
        storage = FlakyStorageProvider(FileSystemStorageProvider(directory))
        service = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            storage, StorageEncryption(StorageTestData.key()), policy, BinaryVersionPublished { }, clock,
        )
        documentId = documents.add(owner).id
    }

    @Test
    fun aFailedInitiationFailsTheSessionAndReleasesTheQuota() {
        storage.failOnInitiate = true
        val bytes = pdfBytes(2)
        assertThrows(ServiceUnavailableException::class.java) { create(bytes) }
        assertEquals(UploadState.FAILED, repository.sessionsInState(UploadState.FAILED).single().state)
        assertEquals(0L, repository.reservationsHeld())
    }

    @Test
    fun aStorageFailureWhileStoringAPartIsReported() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        val part = slice(session, bytes, 1)
        storage.failOnUploadPart = true
        assertThrows(ServiceUnavailableException::class.java) {
            service.putPart(owner, session.id, 1, sha256(part), part.inputStream())
        }
    }

    @Test
    fun aStorageFailureWhileCompletingIsReported() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        for (number in 1..session.expectedParts) {
            val part = slice(session, bytes, number)
            service.putPart(owner, session.id, number, sha256(part), part.inputStream())
        }
        storage.failOnComplete = true
        assertThrows(ServiceUnavailableException::class.java) { service.complete(owner, session.id) }
        assertEquals(UploadState.ACTIVE, repository.session(owner, session.id)?.state)
    }

    private fun create(bytes: ByteArray) = service.createSession(
        owner, documentId,
        CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
    )

    private fun slice(session: UploadSession, bytes: ByteArray, number: Int): ByteArray {
        val start = (number - 1) * session.partSize
        val end = minOf(bytes.size.toLong(), start + session.partSize)
        return bytes.copyOfRange(start.toInt(), end.toInt())
    }
}
