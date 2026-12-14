package com.keepsake.server.domain.storage

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadPlanTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(Instant.parse("2026-01-01T10:00:00Z"))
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
        bytes = pdfBytes(4)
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
    fun anUnknownSessionCannotBePlanned() {
        assertThrows(NotFoundException::class.java) {
            downloads.write(owner, UUID.randomUUID(), null, ByteArrayOutputStream())
        }
    }

    @Test
    fun aVersionFromAnotherDocumentIsNotFound() {
        val other = documents.add(owner).id
        assertThrows(NotFoundException::class.java) {
            downloads.createSession(owner, other, repository.currentVersion(owner, documentId)?.id, null)
        }
    }

    @Test
    fun aVersionThatIsNotAvailableCannotBeDownloaded() {
        val version = DocumentVersion(
            id = UUID.randomUUID(), documentId = documentId, ownerId = owner, versionNumber = 9,
            objectKey = "unused", storageProvider = "filesystem", originalFilename = "lease.pdf",
            mimeType = "application/pdf", fileSize = 4, sha256 = "0".repeat(64),
            encryptionAlgorithm = StorageEncryption.ALGORITHM, state = DocumentState.UPLOADING,
            deviceId = null, createdAt = clock(),
        )
        repository.saveVersion(version)
        assertThrows(ConflictException::class.java) {
            downloads.createSession(owner, documentId, version.id, null)
        }
        val session = DownloadSession(
            UUID.randomUUID(), documentId, owner, version.id, null, clock(), clock().plusSeconds(60),
        )
        repository.saveDownloadSession(session)
        assertThrows(ConflictException::class.java) { downloads.plan(owner, session.id, null) }
    }
}
