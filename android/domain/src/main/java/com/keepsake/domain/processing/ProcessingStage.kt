package com.keepsake.domain.processing

/**
 * Lifecycle of one document processing run. It is finer grained than the job status,
 * so the detail screen can say what the engine is doing while the job still runs.
 * A stage only moves forward, and only along the transitions checked here.
 */
enum class ProcessingStage {
    QUEUED,
    PROCESSING,
    EXTRACTING_TEXT,
    RUNNING_OCR,
    CHUNKING,
    COMPLETED,
    NEEDS_REVIEW,
    FAILED,
    CANCELLED;

    val isTerminal: Boolean
        get() = this == COMPLETED || this == NEEDS_REVIEW || this == FAILED || this == CANCELLED

    val isRunning: Boolean
        get() = this == PROCESSING || this == EXTRACTING_TEXT || this == RUNNING_OCR || this == CHUNKING

    /** Rough share of the work done. A terminal stage reports the value it reached. */
    val progress: Float
        get() = when (this) {
            QUEUED -> 0f
            PROCESSING -> 0.05f
            EXTRACTING_TEXT -> 0.35f
            RUNNING_OCR -> 0.65f
            CHUNKING -> 0.9f
            COMPLETED, NEEDS_REVIEW -> 1f
            FAILED, CANCELLED -> 0f
        }

    fun canTransitionTo(next: ProcessingStage): Boolean = when (this) {
        QUEUED -> next == PROCESSING || next == FAILED || next == CANCELLED
        PROCESSING -> next in setOf(EXTRACTING_TEXT, FAILED, CANCELLED)
        EXTRACTING_TEXT -> next in setOf(RUNNING_OCR, CHUNKING, NEEDS_REVIEW, FAILED, CANCELLED)
        RUNNING_OCR -> next in setOf(EXTRACTING_TEXT, CHUNKING, NEEDS_REVIEW, FAILED, CANCELLED)
        CHUNKING -> next in setOf(COMPLETED, NEEDS_REVIEW, FAILED, CANCELLED)
        COMPLETED -> false
        NEEDS_REVIEW, FAILED, CANCELLED -> next == QUEUED
    }
}
