package com.keepsake.feature.ingest.importer

import com.keepsake.domain.ingest.ImportProgress
import com.keepsake.domain.ingest.IngestionError

/** Per file state of one import session. */
enum class ImportStatus { QUEUED, RUNNING, IMPORTED, DUPLICATE, FAILED, CANCELLED }

/** One selected file and what happened to it. */
data class ImportItem(
    val id: String,
    val name: String,
    val status: ImportStatus = ImportStatus.QUEUED,
    val copiedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val message: String? = null,
) {
    val isPending: Boolean
        get() = status == ImportStatus.QUEUED || status == ImportStatus.RUNNING

    val fraction: Float?
        get() = totalBytes?.takeIf { it > 0 }?.let { (copiedBytes.toFloat() / it).coerceIn(0f, 1f) }
}

/** Immutable state of the import sheet. */
data class ImportUiState(
    val items: List<ImportItem> = emptyList(),
    val isRunning: Boolean = false,
) {
    val hasItems: Boolean
        get() = items.isNotEmpty()

    val importedCount: Int
        get() = items.count { it.status == ImportStatus.IMPORTED }

    val duplicateCount: Int
        get() = items.count { it.status == ImportStatus.DUPLICATE }

    val failedCount: Int
        get() = items.count { it.status == ImportStatus.FAILED }
}

/** Applies one streamed progress update to the matching item. */
internal fun ImportUiState.withProgress(id: String, progress: ImportProgress): ImportUiState =
    copy(
        items = items.map {
            if (it.id != id) it
            else it.copy(copiedBytes = progress.copiedBytes, totalBytes = progress.totalBytes)
        },
    )

/** Short text the import sheet shows for a rejection. */
fun IngestionError.message(): String = when (this) {
    IngestionError.UnsupportedFormat -> "Only PDF and PNG or JPEG images can be imported"
    IngestionError.EmptyFile -> "The file is empty"
    is IngestionError.FileTooLarge -> "The file is larger than the import limit"
    IngestionError.Inaccessible -> "The file could not be read"
    is IngestionError.StorageFailure -> "The file could not be stored"
    is IngestionError.DatabaseFailure -> "The document could not be saved"
    IngestionError.Cancelled -> "The import was cancelled"
}
