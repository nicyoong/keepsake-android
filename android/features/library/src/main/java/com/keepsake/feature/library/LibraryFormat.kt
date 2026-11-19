package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibrarySort
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

/** Compact, human readable file size. Zero and unknown sizes read as "0 B". */
internal fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kilobytes = bytes / 1024.0
    val megabytes = kilobytes / 1024.0
    return when {
        megabytes >= 1.0 -> String.format(Locale.ROOT, "%.1f MB", megabytes)
        kilobytes >= 1.0 -> String.format(Locale.ROOT, "%.0f KB", kilobytes)
        else -> "$bytes B"
    }
}

/** A date only rendering in the given zone. */
internal fun formatDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dateFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

/** Display name for a document type, which is also the file format. */
internal fun docTypeLabel(type: DocType): String = when (type) {
    DocType.PDF -> "PDF"
    DocType.DOCX -> "Word"
    DocType.XLSX -> "Spreadsheet"
    DocType.PPTX -> "Slides"
    DocType.TXT -> "Text"
    DocType.MD -> "Markdown"
    DocType.CSV -> "CSV"
    DocType.IMG -> "Image"
}

/** Display name for a sort order. */
internal fun sortLabel(sort: LibrarySort): String = when (sort) {
    LibrarySort.RECENT -> "Recently added"
    LibrarySort.OLDEST -> "Oldest first"
    LibrarySort.NAME_ASC -> "Name A to Z"
    LibrarySort.NAME_DESC -> "Name Z to A"
    LibrarySort.LARGEST -> "Largest first"
    LibrarySort.SMALLEST -> "Smallest first"
}

/** Display name for a processing state. */
internal fun ingestStateLabel(state: IngestState): String = when (state) {
    IngestState.QUEUED -> "Queued"
    IngestState.PARSING -> "Parsing"
    IngestState.EXTRACTED -> "Extracted"
    IngestState.EMBEDDED -> "Embedded"
    IngestState.READY -> "Ready"
    IngestState.FAILED -> "Failed"
}
