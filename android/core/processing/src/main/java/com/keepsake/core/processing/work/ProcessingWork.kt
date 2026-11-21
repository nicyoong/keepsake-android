package com.keepsake.core.processing.work

import com.keepsake.domain.processing.ProcessingOutcome

/** Shared identifiers and retry policy for the document processing worker. */
object ProcessingWork {
    const val KEY_DOCUMENT_ID = "documentId"
    const val KEY_STAGE = "stage"
    const val KEY_PROGRESS = "progress"
    const val MAX_ATTEMPTS = 3
    const val BACKOFF_SECONDS = 30L

    fun uniqueName(documentId: String) = "process-$documentId"
}

/** What the worker should do after one attempt. */
enum class ProcessingAttempt { SUCCEEDED, RETRY, FAILED }

/** Retries only recoverable failures, and only while attempts remain. */
fun nextProcessingAttempt(
    outcome: ProcessingOutcome,
    attempt: Int,
    maxAttempts: Int = ProcessingWork.MAX_ATTEMPTS,
): ProcessingAttempt = when (outcome) {
    is ProcessingOutcome.Completed,
    is ProcessingOutcome.NeedsReview,
    ProcessingOutcome.Skipped,
    -> ProcessingAttempt.SUCCEEDED

    is ProcessingOutcome.Failed ->
        if (outcome.error.recoverable && attempt + 1 < maxAttempts) {
            ProcessingAttempt.RETRY
        } else {
            ProcessingAttempt.FAILED
        }

    ProcessingOutcome.Cancelled -> ProcessingAttempt.FAILED
}
