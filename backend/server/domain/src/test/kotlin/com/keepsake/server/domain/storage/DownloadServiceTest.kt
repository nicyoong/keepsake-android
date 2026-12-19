package com.keepsake.server.domain.storage

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadServiceTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val policy = StoragePolicy(
        partSize = 16, maxFileSize = 1024, maxParts = 100, maxQuotaBytes = 4096,
    )
    private val seen = mutableListOf<SecurityAuditEvent>()
    private val audit = object : AuditTrail {
        override fun record(event: SecurityAuditEvent) { seen += event }
    }
    private lateinit var uploads: UploadService
    private lateinit var downloads: DownloadService
    private lateinit var documentId: UUID
    private lateinit var bytes: ByteArray

    @BeforeEach
    fun setUp() {
        val storage = FileSystemStorageProvider(directory)
        val encryption = StorageEncryption(StorageTestData.key())
        uploads = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            storage, encryption, policy, BinaryVersionPublished { }, clock, audit,
        )
        downloads = DownloadService(repository, storage, encryption, policy, clock, audit)
        documentId = documents.add(owner).id
        bytes = pdfBytes(6)
        val session = uploads.createSession(
            owner, documentId,
            CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
        )
        for (number in 1..session.session.expectedParts) {
            val start = ((number - 1) * policy.partSize).toInt()
            val end = minOf(bytes.size, start + policy.partSize.toInt())
            val slice = bytes.copyOfRange(start, end)
            uploads.putPart(owner, session.session.id, number, sha256(slice), slice.inputStream())
        }
        uploads.complete(owner, session.session.id)
    }

    @Test
    fun downloadCreationAndStreamAreAudited() {
        val session = downloads.createSession(owner, documentId, null, null)
        downloads.write(owner, session.id, null, ByteArrayOutputStream())
        assertTrue(seen.any { it.action == "DOWNLOAD_CREATED" && it.resourceId == documentId.toString() })
        assertTrue(seen.any { it.action == "DOCUMENT_DOWNLOADED" && it.resourceId == documentId.toString() })
        assertTrue(seen.any { it.action == "UPLOAD_COMPLETED" && it.resourceId == documentId.toString() })
    }

    @Test
    fun theWholeObjectStreamsBackByteForByte() {
        val session = downloads.createSession(owner, documentId, null, "device-2")
        val output = ByteArrayOutputStream()
        val result = downloads.write(owner, session.id, null, output)
        assertArrayEquals(bytes, output.toByteArray())
        assertEquals(bytes.size.toLong(), result.bytesWritten)
        assertEquals(sha256(bytes), result.sha256)
    }

    @Test
    fun aRangeReturnsOnlyTheRequestedBytes() {
        val session = downloads.createSession(owner, documentId, null, null)
        val output = ByteArrayOutputStream()
        val result = downloads.write(owner, session.id, "bytes=5-9", output)
        assertArrayEquals(bytes.copyOfRange(5, 10), output.toByteArray())
        assertEquals(5L, result.bytesWritten)
        assertEquals(true, result.partial)
    }

    @Test
    fun anotherAccountCannotReadTheDownload() {
        val session = downloads.createSession(owner, documentId, null, null)
        assertThrows(NotFoundException::class.java) {
            downloads.write(UUID.randomUUID(), session.id, null, ByteArrayOutputStream())
        }
    }

    @Test
    fun anExpiredDownloadSessionIsRejected() {
        val session = downloads.createSession(owner, documentId, null, null)
        clock.advance(600)
        assertThrows(ConflictException::class.java) {
            downloads.write(owner, session.id, null, ByteArrayOutputStream())
        }
    }

    @Test
    fun aDocumentWithoutABinaryCannotBeDownloaded() {
        assertThrows(NotFoundException::class.java) {
            downloads.createSession(owner, UUID.randomUUID(), null, null)
        }
    }

    @Test
    fun anInvalidRangeIsRejected() {
        val session = downloads.createSession(owner, documentId, null, null)
        assertThrows(com.keepsake.server.common.BadRequestException::class.java) {
            downloads.write(owner, session.id, "bytes=9999-10000", ByteArrayOutputStream())
        }
        assertThrows(com.keepsake.server.common.BadRequestException::class.java) {
            downloads.write(owner, session.id, "bytes=1-2,4-5", ByteArrayOutputStream())
        }
    }
}
