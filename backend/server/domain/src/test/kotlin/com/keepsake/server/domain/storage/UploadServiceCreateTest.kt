package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceCreateTest {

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
    fun anUnknownDocumentCannotStartAnUpload() {
        assertThrows(NotFoundException::class.java) {
            service.createSession(
                owner, UUID.randomUUID(),
                CreateUploadCommand(null, 32, sha256(pdfBytes(2)), "application/pdf", "lease.pdf"),
            )
        }
    }

    @Test
    fun anEmptyFileIsRejected() {
        assertThrows(BadRequestException::class.java) {
            service.createSession(
                owner, documentId,
                CreateUploadCommand(null, 0, sha256(pdfBytes(2)), "application/pdf", "lease.pdf"),
            )
        }
    }

    @Test
    fun aFileWithTooManyPartsIsRejected() {
        val strict = StoragePolicy(partSize = 1, maxFileSize = 100_000, maxParts = 3, maxQuotaBytes = 4096)
        val service = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            FileSystemStorageProvider(directory), StorageEncryption(StorageTestData.key()),
            strict, BinaryVersionPublished { }, clock,
        )
        assertThrows(BadRequestException::class.java) {
            service.createSession(
                owner, documentId,
                CreateUploadCommand(null, 5, sha256(pdfBytes(1)), "application/pdf", "lease.pdf"),
            )
        }
    }

    @Test
    fun aRepeatedCreateReturnsTheSameSession() {
        val bytes = pdfBytes(2)
        val first = create(bytes)
        val again = create(bytes)
        assertEquals(first.session.id, again.session.id)
        assertEquals(first.uploadedParts, again.uploadedParts)
    }

    @Test
    fun anOwnSessionCanBeRead() {
        val bytes = pdfBytes(2)
        val created = create(bytes)
        val view = service.session(owner, created.session.id)
        assertEquals(created.session.id, view.session.id)
        assertEquals(1, view.nextPartNumber)
        assertEquals(0L, view.uploadedBytes)
    }

    private fun create(bytes: ByteArray) = service.createSession(
        owner, documentId,
        CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
    )
}
