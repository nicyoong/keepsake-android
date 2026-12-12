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
