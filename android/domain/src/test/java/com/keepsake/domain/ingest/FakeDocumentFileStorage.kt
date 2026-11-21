package com.keepsake.domain.ingest

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/** In-memory [DocumentFileStorage] used by the ingestion engine tests. */
internal class FakeDocumentFileStorage : DocumentFileStorage {
    val promoted = mutableMapOf<String, ByteArray>()
    val staging = mutableMapOf<String, ByteArray>()
    val local = mutableMapOf<String, File>()
    var failPromote = false
    var failStage: Throwable? = null

    override suspend fun stage(
        documentId: String,
        extension: String,
        maxBytes: Long,
        openStream: () -> InputStream,
        onProgress: (Long) -> Unit,
    ): StagedFile {
        failStage?.let { throw it }
        val bytes = openStream().use { it.readBytes() }
        if (bytes.isEmpty()) throw IngestionException(IngestionError.EmptyFile)
        if (bytes.size.toLong() > maxBytes) {
            throw IngestionException(IngestionError.FileTooLarge(maxBytes))
        }
        onProgress(bytes.size.toLong())
        val path = "staging/$documentId.part"
        staging[path] = bytes
        return StagedFile(documentId, path, extension, bytes.size.toLong(), "hash-${bytes.contentHashCode()}")
    }

    override suspend fun promote(staged: StagedFile): String {
        if (failPromote) throw IOException("disk full")
        val bytes = staging.remove(staged.stagingPath) ?: throw IOException("missing staged file")
        val path = "documents/${staged.documentId}/original.${staged.extension}"
        promoted[path] = bytes
        return path
    }

    override suspend fun delete(relativePath: String) {
        staging.remove(relativePath)
        promoted.remove(relativePath)
    }

    override suspend fun exists(relativePath: String): Boolean =
        relativePath in promoted || relativePath in local

    override fun localFile(relativePath: String): File =
        local[relativePath] ?: throw IOException("not stored")

    override suspend fun open(relativePath: String): InputStream =
        ByteArrayInputStream(promoted[relativePath] ?: throw IOException("not stored"))

    override suspend fun cleanStaging(olderThanMillis: Long): Int {
        val removed = staging.size
        staging.clear()
        return removed
    }
}
