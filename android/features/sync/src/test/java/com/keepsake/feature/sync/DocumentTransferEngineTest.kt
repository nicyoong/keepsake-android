package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.network.DocumentVersionDto
import com.keepsake.core.network.DownloadTicketDto
import com.keepsake.core.network.StorageUsageDto
import com.keepsake.core.network.UploadPartResponseDto
import com.keepsake.core.network.UploadSessionDto
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class DocumentTransferEngineTest {

    private lateinit var db: AppDatabase
    private lateinit var root: File
    private lateinit var remote: FakeRemote
    private lateinit var engine: DocumentTransferEngine

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
        ).build()
        root = Files.createTempDirectory("keepsake-transfer").toFile()
        remote = FakeRemote()
        engine = DocumentTransferEngine(db, remote, TransferFileStore(root))
    }

    @After
    fun tearDown() {
        db.close()
        root.deleteRecursively()
    }

    @Test
    fun `an upload sends every part once and completes`() = runTest {
        val bytes = "0123456789".toByteArray()
        insertDocument("d1", bytes, withFile = true)
        remote.partSize = 4
        remote.expectedParts = 3

        val id = engine.enqueueUpload("d1")!!
        val result = engine.run()

        assertEquals(1, result.completed)
        assertEquals(3, remote.parts.size)
        assertArrayEquals(bytes, remote.uploaded.toByteArray())
        assertEquals("COMPLETED", db.localTransferDao().byId(id)!!.state)
        assertEquals(3, db.localTransferDao().parts(id).size)
    }

    @Test
    fun `a resumed upload skips parts that are already stored`() = runTest {
        val bytes = "0123456789".toByteArray()
        insertDocument("d1", bytes, withFile = true)
        remote.partSize = 4
        remote.expectedParts = 3
        val id = engine.enqueueUpload("d1")!!

        remote.failOnPart = 2
        engine.run()
        val afterFailure = db.localTransferDao().byId(id)!!
        assertEquals("PENDING", afterFailure.state)
        assertEquals(1, db.localTransferDao().parts(id).size)

        remote.failOnPart = null
        val result = engine.run()
        assertEquals(1, result.completed)
        assertEquals(3, remote.parts.size)
        assertArrayEquals(bytes, remote.uploaded.toByteArray())
    }

    @Test
    fun `a download resumes from the length of the temporary file`() = runTest {
        val bytes = "abcdefghij".toByteArray()
        insertDocument("d1", bytes, withFile = false)
        remote.downloadBytes = bytes

        val id = engine.enqueueDownload("d1")!!
        val temp = TransferFileStore(root).temp(id)
        temp.parentFile?.mkdirs()
        temp.writeBytes(bytes.copyOfRange(0, 4))

        val result = engine.run()

        assertEquals(1, result.completed)
        assertEquals(4L, remote.lastRangeOffset)
        val document = db.documentDao().byId("d1")!!
        assertTrue(document.storagePath.isNotBlank())
        assertArrayEquals(bytes, File(root, document.storagePath).readBytes())
        assertEquals("COMPLETED", db.localTransferDao().byId(id)!!.state)
    }

    @Test
    fun `a corrupt download is rejected and never promoted`() = runTest {
        val bytes = "abcdefghij".toByteArray()
        insertDocument("d1", bytes, withFile = false)
        remote.downloadBytes = "abcdefghXX".toByteArray()
        remote.declaredSha = sha(bytes)

        val id = engine.enqueueDownload("d1")!!
        val result = engine.run()

        assertEquals(1, result.failed)
        assertEquals("FAILED", db.localTransferDao().byId(id)!!.state)
        assertTrue(db.documentDao().byId("d1")!!.storagePath.isBlank())
        assertTrue(!TransferFileStore(root).temp(id).exists())
    }

    @Test
    fun `a changed source file is not uploaded`() = runTest {
        val bytes = "0123456789".toByteArray()
        insertDocument("d1", bytes, withFile = true)
        engine.enqueueUpload("d1")!!
        File(root, "keepsake/documents/d1/original.pdf").writeBytes("changed".toByteArray())

        val result = engine.run()

        assertEquals(1, result.failed)
        assertTrue(remote.parts.isEmpty())
    }

    private suspend fun insertDocument(id: String, bytes: ByteArray, withFile: Boolean) {
        val path = if (withFile) {
            File(root, "keepsake/documents/$id/original.pdf").also {
                it.parentFile?.mkdirs()
                it.writeBytes(bytes)
            }
            "keepsake/documents/$id/original.pdf"
        } else {
            ""
        }
        db.documentDao().upsert(
            DocumentEntity(
                id = id, contentHash = sha(bytes), name = "lease.pdf", title = "Lease",
                mimeType = "application/pdf", fileSize = bytes.size.toLong(),
                storagePath = path, type = "PDF", state = "READY", summary = null,
                checksum = sha(bytes), createdAt = 1_000L, updatedAt = 1_000L,
                deletedAt = null, syncStatus = "LOCAL", version = 1,
                syncId = "remote-$id", serverVersion = 1,
            ),
        )
    }

    private fun sha(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun sha(bytes: java.io.ByteArrayOutputStream): String = sha(bytes.toByteArray())
}

private class FakeRemote : TransferRemote {
    var partSize: Long = 5
    var expectedParts: Int = 1
    var failOnPart: Int? = null
    var downloadBytes: ByteArray = ByteArray(0)
    var declaredSha: String? = null
    var lastRangeOffset: Long = -1
    val parts = mutableListOf<Int>()
    val uploaded = java.io.ByteArrayOutputStream()

    override suspend fun createUpload(
        documentId: String,
        size: Long,
        sha256: String,
        mimeType: String,
        filename: String,
    ) = UploadSessionDto(
        uploadId = "upload-1", documentId = documentId, state = "ACTIVE", expectedSize = size,
        sha256 = sha256, mimeType = mimeType, originalFilename = filename, partSize = partSize,
        expectedParts = expectedParts, uploadedBytes = 0, nextPartNumber = 1, expiresAt = "later",
    )

    override suspend fun uploadPart(
        uploadId: String,
        partNumber: Int,
        sha256: String,
        bytes: ByteArray,
    ): UploadPartResponseDto {
        if (partNumber == failOnPart) throw TransferRetryable("NETWORK")
        parts += partNumber
        uploaded.write(bytes)
        return UploadPartResponseDto(partNumber, bytes.size.toLong(), sha256, "e$partNumber", false)
    }

    override suspend fun completeUpload(uploadId: String): DocumentVersionDto {
        val body = uploaded.toByteArray()
        return DocumentVersionDto(
            versionId = "v1", documentId = "remote-d1", versionNumber = 1, state = "AVAILABLE",
            fileSize = body.size.toLong(),
            sha256 = MessageDigest.getInstance("SHA-256").digest(body)
                .joinToString("") { "%02x".format(it) },
            mimeType = "application/pdf", originalFilename = "lease.pdf",
            encryptionAlgorithm = "AES-256-GCM",
        )
    }

    override suspend fun createDownload(documentId: String) = DownloadTicketDto(
        downloadId = "download-1", documentId = documentId, versionId = "v1", expiresAt = "later",
        fileSize = downloadBytes.size.toLong(),
        sha256 = declaredSha ?: MessageDigest.getInstance("SHA-256").digest(downloadBytes)
            .joinToString("") { "%02x".format(it) },
        mimeType = "application/pdf", originalFilename = "lease.pdf",
    )

    override suspend fun downloadRange(downloadId: String, offset: Long): InputStream {
        lastRangeOffset = offset
        return downloadBytes.copyOfRange(offset.toInt(), downloadBytes.size).inputStream()
    }

    override suspend fun usage() = StorageUsageDto(1, 0, 0, 1)
}
