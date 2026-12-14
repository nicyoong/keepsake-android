package com.keepsake.server.domain.storage

import com.keepsake.server.common.NotFoundException
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadStreamTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(Instant.parse("2026-01-01T10:00:00Z"))
    private val policy = StoragePolicy(partSize = 16, maxFileSize = 1024, maxParts = 100, maxQuotaBytes = 4096)
    private lateinit var storage: FlakyStorageProvider
    private lateinit var downloads: DownloadService
    private lateinit var documentId: UUID
    private lateinit var real: DocumentVersion

    @BeforeEach
    fun setUp() {
        storage = FlakyStorageProvider(FileSystemStorageProvider(directory))
        val encryption = StorageEncryption(StorageTestData.key())
        val uploads = UploadService(
            documents, repository,
            object : StorageTransactions { override fun <T> run(block: () -> T) = block() },
            storage, encryption, policy, BinaryVersionPublished { }, clock,
        )
        downloads = DownloadService(repository, storage, encryption, policy, clock)
        documentId = documents.add(owner).id
        val bytes = pdfBytes(4)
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
        real = uploads.complete(owner, session.session.id)
    }

    @Test
    fun aVersionWithoutStoredPartsCannotBeStreamed() {
        val empty = copyVersion(state = DocumentState.AVAILABLE, sha = real.sha256, copyParts = false)
        assertThrows(NotFoundException::class.java) { download(empty) }
    }

    @Test
    fun aStoredObjectWithAWrongChecksumIsRejected() {
        val broken = copyVersion(state = DocumentState.AVAILABLE, sha = "0".repeat(64))
        assertThrows(IntegrityException::class.java) { download(broken) }
    }

    @Test
    fun aTruncatedStoredObjectIsRejected() {
        storage.truncatedBytes = 10
        val copy = copyVersion(state = DocumentState.AVAILABLE, sha = real.sha256)
        assertThrows(IntegrityException::class.java) { download(copy) }
    }

    private fun copyVersion(
        state: DocumentState,
        sha: String,
        copyParts: Boolean = true,
    ): DocumentVersion {
        val copy = DocumentVersion(
            id = UUID.randomUUID(), documentId = documentId, ownerId = owner, versionNumber = 2,
            objectKey = real.objectKey, storageProvider = real.storageProvider,
            originalFilename = real.originalFilename, mimeType = real.mimeType,
            fileSize = real.fileSize, sha256 = sha, encryptionAlgorithm = real.encryptionAlgorithm,
            state = state, deviceId = null, createdAt = clock(),
        )
        repository.saveVersion(copy)
        if (copyParts) repository.parts(real.id).forEach { repository.savePart(copy.id, it) }
        return copy
    }

    private fun download(version: DocumentVersion) {
        val session = downloads.createSession(owner, documentId, version.id, null)
        downloads.write(owner, session.id, null, ByteArrayOutputStream())
    }
}
