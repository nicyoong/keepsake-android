package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val published = mutableListOf<DocumentVersion>()
    private lateinit var storage: FileSystemStorageProvider
    private lateinit var service: UploadService
    private lateinit var documentId: UUID

    private val policy = StoragePolicy(
        partSize = 16, maxFileSize = 100_000, maxParts = 1000, maxQuotaBytes = 4096,
    )

    @BeforeEach
    fun setUp() {
        storage = FileSystemStorageProvider(directory)
        service = serviceWith(NoopDocumentScanner)
        documentId = documents.add(owner).id
    }

    private fun serviceWith(scanner: DocumentScanner) = UploadService(
        documents, repository, object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
        storage, StorageEncryption(StorageTestData.key()), policy,
        BinaryVersionPublished { published += it }, clock, scanner = scanner,
    )

    @Test
    fun aFileRejectedByTheScannerIsDeletedAndNotPublished() {
        val rejecting = serviceWith(object : DocumentScanner {
            override fun requireClean(content: java.io.InputStream) {
                assertTrue(String(content.readBytes()).contains("Keepsake test document"))
                throw BadRequestException("MALWARE_DETECTED", "The file was rejected by the malware scan")
            }
        })
        val bytes = pdfBytes(3)
        val session = rejecting.createSession(
            owner, documentId,
            CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
        )
        for (number in 1..session.session.expectedParts) {
            val slice = slice(session.session, bytes, number)
            rejecting.putPart(owner, session.session.id, number, sha256(slice), slice.inputStream())
        }
        val failure = assertThrows(BadRequestException::class.java) {
            rejecting.complete(owner, session.session.id)
        }
        assertEquals("MALWARE_DETECTED", failure.code)
        assertEquals(UploadState.FAILED, repository.session(owner, session.session.id)?.state)
        assertEquals(0, published.size)
        assertEquals(0L, repository.usedBytes())
    }

    @Test
    fun aMultipartUploadCreatesOneAvailableVersion() {
        val bytes = pdfBytes(6)
        val session = create(bytes)
        assertTrue(session.session.expectedParts > 1)
        uploadParts(session.session, bytes)
        val version = service.complete(owner, session.session.id)
        assertEquals(DocumentState.AVAILABLE, version.state)
        assertEquals(bytes.size.toLong(), version.fileSize)
        assertEquals(sha256(bytes), version.sha256)
        assertEquals(DocumentState.AVAILABLE, repository.documentState(owner, documentId))
        assertEquals(1, published.size)
        assertEquals(bytes.size.toLong(), repository.usedBytes())
    }

    @Test
    fun aRepeatedPartIsIdempotent() {
        val bytes = pdfBytes(2)
        val session = create(bytes)
        val part = firstPart(session.session, bytes)
        service.putPart(owner, session.session.id, 1, part.first, part.second.inputStream())
        val again = service.putPart(owner, session.session.id, 1, part.first, part.second.inputStream())
        assertTrue(again.alreadyStored)
        assertEquals(1, repository.parts(session.session.id).size)
    }

    @Test
    fun aPartWithTheWrongChecksumIsRejected() {
        val bytes = pdfBytes(2)
        val session = create(bytes)
        val part = firstPart(session.session, bytes)
        assertThrows(BadRequestException::class.java) {
            service.putPart(owner, session.session.id, 1, "0".repeat(64), part.second.inputStream())
        }
    }

    @Test
    fun anInterruptedUploadResumesWithoutResendingParts() {
        val bytes = pdfBytes(6)
        val session = create(bytes)
        val first = firstPart(session.session, bytes)
        service.putPart(owner, session.session.id, 1, first.first, first.second.inputStream())
        assertThrows(BadRequestException::class.java) {
            service.complete(owner, session.session.id)
        }
        for (number in 2..session.session.expectedParts) {
            val slice = slice(session.session, bytes, number)
            service.putPart(owner, session.session.id, number, sha256(slice), slice.inputStream())
        }
        val version = service.complete(owner, session.session.id)
        assertEquals(DocumentState.AVAILABLE, version.state)
        assertEquals(1, repository.parts(session.session.id).count { it.partNumber == 1 })
    }

    @Test
    fun aCorruptedObjectFailsVerificationAndReleasesTheQuota() {
        val bytes = pdfBytes(3)
        val session = create(bytes)
        uploadParts(session.session, bytes)
        val part = directory.resolve(".uploads").resolve(session.session.providerUploadId)
            .resolve("00001.part")
        val corrupted = Files.readAllBytes(part)
        corrupted[corrupted.lastIndex] = (corrupted.last() + 1).toByte()
        Files.write(part, corrupted)
        assertThrows(IntegrityException::class.java) {
            service.complete(owner, session.session.id)
        }
        assertEquals(UploadState.FAILED, repository.session(owner, session.session.id)?.state)
        assertEquals(0L, repository.reservationsHeld())
        assertEquals(0L, repository.usedBytes())
    }

    @Test
    fun aQuotaIsReservedAndReleasedOnCancel() {
        val bytes = pdfBytes(2)
        val session = create(bytes)
        assertEquals(bytes.size.toLong(), repository.quota(owner, policy.maxQuotaBytes).reservedBytes)
        service.cancel(owner, session.session.id)
        assertEquals(0L, repository.reservationsHeld())
        assertEquals(UploadState.CANCELLED, repository.session(owner, session.session.id)?.state)
    }

    @Test
    fun anUploadAboveTheQuotaIsRejectedBeforeItStarts() {
        assertThrows(ConflictException::class.java) {
            service.createSession(
                owner, documentId,
                CreateUploadCommand(null, 5_000, "a".repeat(64), "application/pdf", "big.pdf"),
            )
        }
        assertEquals(0L, repository.reservationsHeld())
    }

    @Test
    fun aForeignSessionIsNotVisible() {
        val session = create(pdfBytes(2))
        assertThrows(NotFoundException::class.java) {
            service.session(UUID.randomUUID(), session.session.id)
        }
    }

    private fun create(bytes: ByteArray) = service.createSession(
        owner, documentId,
        CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
    )

    private fun uploadParts(session: UploadSession, bytes: ByteArray) {
        for (number in 1..session.expectedParts) {
            val slice = slice(session, bytes, number)
            service.putPart(owner, session.id, number, sha256(slice), slice.inputStream())
        }
    }

    private fun firstPart(session: UploadSession, bytes: ByteArray): Pair<String, ByteArray> {
        val slice = slice(session, bytes, 1)
        return sha256(slice) to slice
    }

    private fun slice(session: UploadSession, bytes: ByteArray, number: Int): ByteArray {
        val start = (number - 1) * session.partSize
        val end = minOf(bytes.size.toLong(), start + session.partSize)
        return bytes.copyOfRange(start.toInt(), end.toInt())
    }
}
