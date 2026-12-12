package com.keepsake.feature.sync

import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.LocalTransferEntity
import com.keepsake.core.database.TransferPartEntity
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class TransferRunResult(
    val attempted: Int,
    val completed: Int,
    val failed: Int,
    val retryable: Boolean,
)

class TransferFatal(val category: String) : Exception(category)
class TransferRetryable(val category: String) : Exception(category)

/** Relative file paths under the app files directory, for source and staged content. */
class TransferFileStore(private val root: File) {

    fun source(document: DocumentEntity): File? =
        document.storagePath.takeIf { it.isNotBlank() }?.let { File(root, it) }

    fun temp(transferId: String): File =
        File(root, "keepsake/transfers/$transferId.part").also { it.parentFile?.mkdirs() }

    fun finalFile(documentId: String, version: Int?): File =
        File(root, "keepsake/downloads/$documentId/v${version ?: 1}.bin")
            .also { it.parentFile?.mkdirs() }

    fun relative(file: File): String = file.relativeTo(root).invariantSeparatorsPath
}

/**
 * Resumable binary upload and download over the storage API. All state lives in Room and
 * in a temporary file, so process death resumes from the last stored part or byte. A
 * download is promoted only after its size and SHA-256 match.
 */
@Singleton
class DocumentTransferEngine @Inject constructor(
    private val database: AppDatabase,
    private val remote: TransferRemote,
    private val files: TransferFileStore,
) {

    suspend fun enqueueUpload(documentId: String): String? {
        val document = database.documentDao().byId(documentId) ?: return null
        val remoteId = document.syncId?.takeIf { it.isNotBlank() } ?: return null
        if (document.storagePath.isBlank() || document.checksum.isNullOrBlank()) return null
        val id = UUID.randomUUID().toString()
        val now = now()
        database.localTransferDao().upsert(
            LocalTransferEntity(
                id = id, documentId = document.id, direction = UPLOAD, state = PENDING,
                remoteDocumentId = remoteId, versionNumber = null, sessionId = null,
                filename = document.name, mimeType = document.mimeType,
                expectedSize = document.fileSize, sha256 = document.checksum.orEmpty(),
                partSize = 0, expectedParts = 0, bytesTransferred = 0, attemptCount = 0,
                lastError = null, createdAt = now, updatedAt = now,
            ),
        )
        return id
    }

    suspend fun enqueueDownload(documentId: String): String? {
        val document = database.documentDao().byId(documentId) ?: return null
        val remoteId = document.syncId?.takeIf { it.isNotBlank() } ?: return null
        val id = UUID.randomUUID().toString()
        val now = now()
        database.localTransferDao().upsert(
            LocalTransferEntity(
                id = id, documentId = document.id, direction = DOWNLOAD, state = PENDING,
                remoteDocumentId = remoteId, versionNumber = null, sessionId = null,
                filename = document.name, mimeType = document.mimeType, expectedSize = 0,
                sha256 = "", partSize = 0, expectedParts = 0, bytesTransferred = 0,
                attemptCount = 0, lastError = null, createdAt = now, updatedAt = now,
            ),
        )
        return id
    }

    suspend fun run(): TransferRunResult {
        val dao = database.localTransferDao()
        val rows = dao.active(MAX_PER_RUN)
        var completed = 0
        var failed = 0
        var retryable = false
        for (row in rows) {
            val outcome = runCatching {
                if (row.direction == UPLOAD) upload(row) else download(row)
            }
            outcome.onSuccess {
                completed += 1
            }.onFailure { error ->
                val retry = error !is TransferFatal
                if (retry) retryable = true else failed += 1
                dao.updateState(
                    row.id,
                    if (retry) PENDING else FAILED,
                    category(error),
                    now(),
                    attempts = if (retry) 1 else 0,
                )
            }
        }
        return TransferRunResult(rows.size, completed, failed, retryable)
    }

    suspend fun cancel(transferId: String) {
        val dao = database.localTransferDao()
        dao.updateState(transferId, CANCELLED, null, now())
        files.temp(transferId).delete()
    }

    private suspend fun upload(transfer: LocalTransferEntity) {
        val document = requireDocument(transfer)
        val source = files.source(document)?.takeIf { it.isFile }
            ?: throw TransferFatal("SOURCE_MISSING")
        if (source.length() != transfer.expectedSize || sha256(source) != transfer.sha256) {
            throw TransferFatal("SOURCE_CHANGED")
        }
        var sessionId = transfer.sessionId
        var partSize = transfer.partSize
        var expectedParts = transfer.expectedParts
        if (sessionId == null || partSize <= 0 || expectedParts <= 0) {
            val session = remote.createUpload(
                transfer.remoteDocumentId, transfer.expectedSize, transfer.sha256,
                transfer.mimeType, transfer.filename,
            )
            sessionId = session.uploadId
            partSize = session.partSize
            expectedParts = session.expectedParts
            database.localTransferDao().attachSession(transfer.id, sessionId, partSize, expectedParts, now())
            database.localTransferDao().updateState(transfer.id, UPLOADING, null, now())
        }
        val stored = database.localTransferDao().parts(transfer.id).map { it.partNumber }.toSet()
        var sent = database.localTransferDao().parts(transfer.id).sumOf { it.size }
        RandomAccessFile(source, "r").use { file ->
            for (number in 1..expectedParts) {
                if (number in stored) continue
                val start = (number - 1) * partSize
                val length = minOf(partSize, transfer.expectedSize - start)
                if (length <= 0) throw TransferFatal("SOURCE_CHANGED")
                val bytes = ByteArray(length.toInt())
                file.seek(start)
                file.readFully(bytes)
                val checksum = sha256(bytes)
                val part = remote.uploadPart(sessionId, number, checksum, bytes)
                database.localTransferDao().upsertPart(
                    TransferPartEntity(transfer.id, number, length, checksum, part.etag, now()),
                )
                sent += length
                database.localTransferDao().progress(transfer.id, sent, now())
            }
        }
        val version = remote.completeUpload(sessionId)
        if (version.fileSize != transfer.expectedSize || version.sha256 != transfer.sha256) {
            throw TransferFatal("INTEGRITY_FAILED")
        }
        if (sha256(source) != transfer.sha256) throw TransferFatal("SOURCE_CHANGED")
        database.localTransferDao().updateState(transfer.id, COMPLETED, null, now())
    }

    private suspend fun download(transfer: LocalTransferEntity) {
        val document = requireDocument(transfer)
        val ticket = remote.createDownload(transfer.remoteDocumentId)
        database.localTransferDao().describeDownload(
            transfer.id, ticket.fileSize, ticket.sha256, ticket.mimeType,
            ticket.originalFilename, null, now(),
        )
        val temp = files.temp(transfer.id)
        var existing = if (temp.isFile) temp.length() else 0L
        if (existing > ticket.fileSize) {
            temp.delete()
            existing = 0
        }
        if (existing < ticket.fileSize) {
            database.localTransferDao().updateState(transfer.id, DOWNLOADING, null, now())
            val input = remote.downloadRange(ticket.downloadId, existing)
            input.use { stream ->
                temp.parentFile?.mkdirs()
                FileOutputStream(temp, true).use { output -> stream.copyTo(output) }
            }
            database.localTransferDao().progress(transfer.id, temp.length(), now())
        }
        if (temp.length() != ticket.fileSize) throw TransferRetryable("SIZE_MISMATCH")
        if (sha256(temp) != ticket.sha256) {
            temp.delete()
            throw TransferFatal("INTEGRITY_FAILED")
        }
        val final = files.finalFile(document.id, null)
        if (!temp.renameTo(final)) {
            temp.copyTo(final, overwrite = true)
            temp.delete()
        }
        database.documentDao().upsert(
            document.copy(
                storagePath = files.relative(final), fileSize = ticket.fileSize,
                checksum = ticket.sha256, mimeType = ticket.mimeType, name = ticket.originalFilename,
                state = "READY", updatedAt = now(), syncStatus = SYNCED,
            ),
        )
        database.localTransferDao().updateState(transfer.id, COMPLETED, null, now())
    }

    private suspend fun requireDocument(transfer: LocalTransferEntity): DocumentEntity =
        database.documentDao().byId(transfer.documentId)
            ?: throw TransferFatal("DOCUMENT_MISSING")

    private fun category(error: Throwable): String = when (error) {
        is TransferFatal -> error.category
        is TransferRetryable -> error.category
        else -> "NETWORK"
    }

    private fun now(): Long = System.currentTimeMillis()

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        const val UPLOAD = "UPLOAD"
        const val DOWNLOAD = "DOWNLOAD"
        const val PENDING = "PENDING"
        const val UPLOADING = "UPLOADING"
        const val DOWNLOADING = "DOWNLOADING"
        const val COMPLETED = "COMPLETED"
        const val FAILED = "FAILED"
        const val CANCELLED = "CANCELLED"
        private const val SYNCED = "SYNCED"
        private const val MAX_PER_RUN = 5
    }
}
