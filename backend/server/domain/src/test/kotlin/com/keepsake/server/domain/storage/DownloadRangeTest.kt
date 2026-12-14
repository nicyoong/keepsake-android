package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadRangeTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val policy = StoragePolicy(partSize = 16, maxFileSize = 1024, maxParts = 100, maxQuotaBytes = 4096)
    private lateinit var downloads: DownloadService
    private lateinit var documentId: UUID
    private lateinit var bytes: ByteArray

    @BeforeEach
    fun setUp() {
        val storage = FileSystemStorageProvider(directory)
        val encryption = StorageEncryption(StorageTestData.key())
        val uploads = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            storage, encryption, policy, BinaryVersionPublished { }, clock,
        )
        downloads = DownloadService(repository, storage, encryption, policy, clock)
        documentId = documents.add(owner).id
        bytes = pdfBytes(6)
        val session = uploads.createSession(
            owner, documentId,
            CreateUploadCommand("device-1", bytes.size.toLong(), sha256(bytes), "application/pdf", "lease.pdf"),
        )
        for (number in 1..session.session.expectedParts) {
            val start = ((number - 1) * policy.partSize).toInt()
            val end = minOf(bytes.size, start + policy.partSize.toInt())
            val part = bytes.copyOfRange(start, end)
            uploads.putPart(owner, session.session.id, number, sha256(part), part.inputStream())
        }
        uploads.complete(owner, session.session.id)
    }

    @Test
    fun rangesAreParsedInsideTheObject() {
        assertEquals(ByteRange(92, 99), ByteRange.parse("bytes=-8", 100))
        assertEquals(ByteRange(5, 99), ByteRange.parse("bytes=5-", 100))
        assertEquals(ByteRange(5, 9), ByteRange.parse("bytes=5-1000", 10))
        assertNull(ByteRange.parse(null, 10))
        assertNull(ByteRange.parse("   ", 10))
    }

    @Test
    fun aMalformedRangeIsRejected() {
        val headers = listOf("bytes=-x", "bytes=-0", "bytes=abc-", "bytes=7-3", "bytes=100-", "bytes=1-2,4-5", "bytes=")
        for (header in headers) {
            assertThrows(BadRequestException::class.java) { ByteRange.parse(header, 10) }
        }
    }

    @Test
    fun aPlanReportsTheRequestedLength() {
        val session = downloads.createSession(owner, documentId, null, null)
        val plan = downloads.plan(owner, session.id, "bytes=0-9")
        assertTrue(plan.partial)
        assertEquals(10L, plan.contentLength)
        assertEquals(bytes.size.toLong(), downloads.plan(owner, session.id, null).contentLength)
    }

    @Test
    fun aSuffixRangeReturnsTheLastBytes() {
        val session = downloads.createSession(owner, documentId, null, null)
        val output = ByteArrayOutputStream()
        val result = downloads.write(owner, session.id, "bytes=-6", output)
        assertArrayEquals(bytes.copyOfRange(bytes.size - 6, bytes.size), output.toByteArray())
        assertEquals(6L, result.bytesWritten)
    }

    @Test
    fun aRangeThatStartsInALaterPartSkipsTheEarlierParts() {
        val session = downloads.createSession(owner, documentId, null, null)
        val output = ByteArrayOutputStream()
        val result = downloads.write(owner, session.id, "bytes=40-45", output)
        assertArrayEquals(bytes.copyOfRange(40, 46), output.toByteArray())
        assertEquals(6L, result.bytesWritten)
        assertEquals(bytes.size.toLong(), result.totalSize)
    }
}
