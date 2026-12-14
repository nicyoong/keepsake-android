package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServicePartTest {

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
    fun aPartOutsideTheRangeIsRejected() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        val part = slice(session, bytes, 1)
        assertThrows(BadRequestException::class.java) {
            service.putPart(owner, session.id, 0, sha256(part), part.inputStream())
        }
        assertThrows(BadRequestException::class.java) {
            service.putPart(owner, session.id, session.expectedParts + 1, sha256(part), part.inputStream())
        }
    }

    @Test
    fun aPartWithTheWrongSizeIsRejected() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        val part = slice(session, bytes, 1)
        assertThrows(BadRequestException::class.java) {
            service.putPart(owner, session.id, 1, sha256(part), part.copyOfRange(0, 5).inputStream())
        }
    }

    @Test
    fun aPartWithDifferentContentIsRejected() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        val first = slice(session, bytes, 1)
        val other = first.copyOf().also { it[0] = (it[0] + 1).toByte() }
        service.putPart(owner, session.id, 1, sha256(first), first.inputStream())
        assertThrows(ConflictException::class.java) {
            service.putPart(owner, session.id, 1, sha256(other), other.inputStream())
        }
    }

    @Test
    fun anExpiredSessionTakesNoMoreParts() {
        val bytes = pdfBytes(2)
        val session = create(bytes).session
        val part = slice(session, bytes, 1)
        clock.advance(25 * 60 * 60)
        assertThrows(ConflictException::class.java) {
            service.putPart(owner, session.id, 1, sha256(part), part.inputStream())
        }
        assertEquals(UploadState.EXPIRED, repository.session(owner, session.id)?.state)
        assertEquals(0L, repository.reservationsHeld())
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
