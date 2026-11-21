package com.keepsake.domain.ingest

import java.io.File
import java.io.InputStream

/** Raised by a storage implementation so the engine can report a precise outcome. */
class IngestionException(
    val error: IngestionError,
    cause: Throwable? = null,
) : Exception(cause)

/** A complete private copy waiting to be promoted out of staging. */
data class StagedFile(
    val documentId: String,
    val stagingPath: String,
    val extension: String,
    val sizeBytes: Long,
    val sha256: String,
)

/**
 * Owns the private files of imported documents. Every path is relative to the app
 * storage root, so no caller handles or displays an absolute path.
 */
interface DocumentFileStorage {
    suspend fun stage(
        documentId: String,
        extension: String,
        maxBytes: Long,
        openStream: () -> InputStream,
        onProgress: (Long) -> Unit = {},
    ): StagedFile

    suspend fun promote(staged: StagedFile): String
    suspend fun delete(relativePath: String)
    suspend fun exists(relativePath: String): Boolean
    suspend fun open(relativePath: String): InputStream

    /** The private file behind a relative path, for parsers that need random access. */
    fun localFile(relativePath: String): File

    /** Removes staging files older than the age limit. Returns how many were removed. */
    suspend fun cleanStaging(olderThanMillis: Long): Int
}
