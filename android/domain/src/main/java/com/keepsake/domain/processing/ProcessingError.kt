package com.keepsake.domain.processing

/** Stable error categories, stored on the job so a retry decision survives a restart. */
enum class ProcessingErrorCategory {
    SOURCE_MISSING,
    UNSUPPORTED_FORMAT,
    CORRUPT_DOCUMENT,
    ENCRYPTED_DOCUMENT,
    OCR_UNAVAILABLE,
    OCR_FAILED,
    STORAGE_FAILURE,
    DATABASE_FAILURE,
    CANCELLED,
    UNKNOWN,
}

/**
 * A processing failure with a category and a recoverability flag. Recoverable failures
 * are retried by the worker; the rest are terminal until the user asks again.
 */
sealed interface ProcessingError {
    val category: ProcessingErrorCategory
    val recoverable: Boolean
    val detail: String?

    data class MissingSource(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.SOURCE_MISSING
        override val recoverable = false
    }

    data class UnsupportedFormat(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.UNSUPPORTED_FORMAT
        override val recoverable = false
    }

    data class CorruptDocument(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.CORRUPT_DOCUMENT
        override val recoverable = false
    }

    data class EncryptedDocument(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.ENCRYPTED_DOCUMENT
        override val recoverable = false
    }

    data class OcrUnavailable(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.OCR_UNAVAILABLE
        override val recoverable = true
    }

    data class OcrFailed(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.OCR_FAILED
        override val recoverable = true
    }

    data class StorageFailure(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.STORAGE_FAILURE
        override val recoverable = true
    }

    data class DatabaseFailure(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.DATABASE_FAILURE
        override val recoverable = true
    }

    data object Cancelled : ProcessingError {
        override val category = ProcessingErrorCategory.CANCELLED
        override val recoverable = true
        override val detail: String? = null
    }

    data class Unknown(override val detail: String? = null) : ProcessingError {
        override val category = ProcessingErrorCategory.UNKNOWN
        override val recoverable = true
    }
}

/** Carries a [ProcessingError] through code that only throws exceptions. */
class DocumentProcessingException(val error: ProcessingError) : Exception(error.detail)
