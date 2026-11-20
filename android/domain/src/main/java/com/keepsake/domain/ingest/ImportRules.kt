package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType

/**
 * Limits for one import. [maxFileSizeBytes] is configurable per app build; the engine
 * checks the declared size first and the storage layer enforces the same limit while
 * streaming, because a declared size is only a hint.
 */
data class ImportRules(
    val maxFileSizeBytes: Long = DEFAULT_MAX_FILE_SIZE_BYTES,
    val supportedTypes: Set<DocType> = setOf(DocType.PDF, DocType.IMG),
) {
    /** Returns the rejection for a file, or null when the file may be read. */
    fun validate(
        declaredMimeType: String?,
        declaredSizeBytes: Long?,
        detected: DetectedFormat?,
    ): IngestionError? {
        if (detected == null || detected.type !in supportedTypes) {
            return IngestionError.UnsupportedFormat
        }
        if (declaredSizeBytes != null && declaredSizeBytes > maxFileSizeBytes) {
            return IngestionError.FileTooLarge(maxFileSizeBytes)
        }
        if (declaredSizeBytes != null && declaredSizeBytes <= 0L) {
            return IngestionError.EmptyFile
        }
        val declared = normalize(declaredMimeType)
        if (declared != null && declared in KNOWN_MIME_TYPES && declared != detected.mimeType) {
            return IngestionError.UnsupportedFormat
        }
        return null
    }

    private fun normalize(mimeType: String?): String? = mimeType
        ?.substringBefore(';')
        ?.trim()
        ?.lowercase()
        ?.let { if (it == "image/jpg") "image/jpeg" else it }

    companion object {
        /** 100 MiB, large enough for a scanned document and small enough to copy quickly. */
        const val DEFAULT_MAX_FILE_SIZE_BYTES = 100L * 1024 * 1024
        val KNOWN_MIME_TYPES = setOf("application/pdf", "image/jpeg", "image/png")
    }
}
