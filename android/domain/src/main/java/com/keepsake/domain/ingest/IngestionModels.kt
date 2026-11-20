package com.keepsake.domain.ingest

import com.keepsake.core.model.Document
import java.io.InputStream

/**
 * A file offered to the ingestion engine. Content is read through [openStream], so
 * Android URI types stay in the feature layer and the engine reads a plain stream.
 */
interface ImportableFile {
    val displayName: String
    val declaredMimeType: String?
    val declaredSizeBytes: Long?
    fun openStream(): InputStream
}

/** Why an import did not produce a document. The presentation layer owns the wording. */
sealed interface IngestionError {
    data object UnsupportedFormat : IngestionError
    data object EmptyFile : IngestionError
    data class FileTooLarge(val limitBytes: Long) : IngestionError
    data object Inaccessible : IngestionError
    data class StorageFailure(val reason: String) : IngestionError
    data class DatabaseFailure(val reason: String) : IngestionError
    data object Cancelled : IngestionError
}

/** The outcome of one import attempt. */
sealed interface IngestionResult {
    data class Imported(val document: Document) : IngestionResult
    data class Duplicate(val documentId: String, val title: String) : IngestionResult
    data class Rejected(val error: IngestionError) : IngestionResult
}

/** Byte progress of one streamed copy. A null total means the source did not report one. */
data class ImportProgress(
    val copiedBytes: Long,
    val totalBytes: Long?,
)
