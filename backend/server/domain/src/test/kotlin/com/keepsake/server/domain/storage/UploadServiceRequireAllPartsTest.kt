package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceRequireAllPartsTest {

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
    fun aWrongTotalSizeIsRejected() {
        val session = upload(pdfBytes(2))
        repository.saveSession(session.copy(expectedSize = session.expectedSize + 1))
        assertThrows(BadRequestException::class.java) { service.complete(owner, session.id) }
    }

    @Test
    fun aWrongPartSizeIsRejected() {
        val session = upload(pdfBytes(2))
        repository.saveSession(session.copy(partSize = session.partSize - 4))
        assertThrows(BadRequestException::class.java) { service.complete(owner, session.id) }
    }

    private fun upload(bytes: ByteArray): UploadSession {
        val session = service.createSession(
            owner, documentId,
            CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
        ).session
        for (number in 1..session.expectedParts) {
            val start = (number - 1) * session.partSize
            val end = minOf(bytes.size.toLong(), start + session.partSize)
            val part = bytes.copyOfRange(start.toInt(), end.toInt())
            service.putPart(owner, session.id, number, sha256(part), part.inputStream())
        }
        return session
    }
}
