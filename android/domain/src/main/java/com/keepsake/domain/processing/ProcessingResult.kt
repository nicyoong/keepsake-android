package com.keepsake.domain.processing

/** What one successful extraction stored. */
data class ProcessingResult(
    val pageCount: Int,
    val chunkCount: Int,
    val ocrPageCount: Int,
    val durationMillis: Long,
)

/** The outcome of one processing run, mapped by the worker to retry or failure. */
sealed interface ProcessingOutcome {
    data class Completed(val result: ProcessingResult) : ProcessingOutcome
    data class NeedsReview(val result: ProcessingResult) : ProcessingOutcome
    data class Failed(val error: ProcessingError) : ProcessingOutcome
    data object Cancelled : ProcessingOutcome

    /** The job already finished, so this run did nothing. */
    data object Skipped : ProcessingOutcome
}
