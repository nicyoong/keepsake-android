package com.keepsake.feature.ingest.work

/** Shared identifiers and retry policy for the post import validation worker. */
internal object IngestionWork {
    const val KEY_DOCUMENT_ID = "documentId"
    const val MAX_ATTEMPTS = 3
    const val BACKOFF_SECONDS = 30L
    const val STALE_STAGING_MILLIS = 24L * 60 * 60 * 1000

    fun uniqueName(documentId: String) = "validate-$documentId"
}

/** What the worker should do after one attempt. */
internal enum class IngestionAttempt { SUCCEEDED, RETRY, FAILED }

internal fun nextAttempt(valid: Boolean, attempt: Int, maxAttempts: Int = IngestionWork.MAX_ATTEMPTS) =
    when {
        valid -> IngestionAttempt.SUCCEEDED
        attempt + 1 < maxAttempts -> IngestionAttempt.RETRY
        else -> IngestionAttempt.FAILED
    }
