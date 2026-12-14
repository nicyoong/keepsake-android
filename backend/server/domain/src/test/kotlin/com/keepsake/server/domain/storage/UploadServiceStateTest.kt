package com.keepsake.server.domain.storage

import com.keepsake.server.common.ConflictException
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceStateTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val policy = StoragePolicy(partSize = 16, maxFileSize = 100_000, maxParts = 1000, maxQuotaBytes = 4096)
    private lateinit var service: UploadService
    private lateinit var documentId: UUID

    @BeforeEach
    fun setUp() {
        service = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            FileSystemStorageProvider(directory), StorageEncryption(StorageTestData.key()),
            policy, BinaryVersionPublished { }, clock,
        )
        documentId = documents.add(owner).id
    }

    @Test
    fun aCancelledUploadCannotBeCompleted() {
        val session = create(pdfBytes(2)).session
        service.cancel(owner, session.id)
        assertThrows(ConflictException::class.java) { service.complete(owner, session.id) }
    }

    @Test
    fun aCancelledSessionTakesNoMoreParts() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        service.cancel(owner, session.id)
        val part = bytes.copyOfRange(0, session.partSize.toInt())
        assertThrows(ConflictException::class.java) {
            service.putPart(owner, session.id, 1, sha256(part), part.inputStream())
        }
    }

    @Test
    fun aCompletedUploadCannotBeCancelled() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        for (number in 1..session.expectedParts) {
            val start = (number - 1) * session.partSize
            val end = minOf(bytes.size.toLong(), start + session.partSize)
            val part = bytes.copyOfRange(start.toInt(), end.toInt())
            service.putPart(owner, session.id, number, sha256(part), part.inputStream())
        }
        service.complete(owner, session.id)
        assertThrows(ConflictException::class.java) { service.cancel(owner, session.id) }
    }

    @Test
    fun aRepeatedCompleteReturnsTheSameVersion() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        for (number in 1..session.expectedParts) {
            val start = (number - 1) * session.partSize
            val end = minOf(bytes.size.toLong(), start + session.partSize)
            val part = bytes.copyOfRange(start.toInt(), end.toInt())
            service.putPart(owner, session.id, number, sha256(part), part.inputStream())
        }
        val version = service.complete(owner, session.id)
        assertEquals(version, service.complete(owner, session.id))
    }

    private fun create(bytes: ByteArray) = service.createSession(
        owner, documentId,
        CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
    )
}
