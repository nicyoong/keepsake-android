package com.keepsake.feature.library.detail

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.processing.ProcessingStage

/** What the detail screen says about the extraction of one document. */
data class ProcessingUiState(
    val stage: ProcessingStage?,
    val progress: Float,
    val isRunning: Boolean,
    val error: String?,
    val errorCategory: String?,
    val canRetry: Boolean,
)

/** Picks the newest extraction job, or null when the document was never processed. */
internal fun List<ProcessingJob>.toProcessingUiState(): ProcessingUiState? {
    val job = filter { it.type == ProcessingJobType.EXTRACT }.maxByOrNull { it.createdAt }
        ?: return null
    val stage = job.stage?.let { code -> ProcessingStage.entries.firstOrNull { it.name == code } }
    return ProcessingUiState(
        stage = stage,
        progress = stage?.progress ?: 0f,
        isRunning = stage?.isRunning == true,
        error = job.lastError,
        errorCategory = job.errorCategory,
        canRetry = stage == ProcessingStage.FAILED ||
            stage == ProcessingStage.NEEDS_REVIEW ||
            stage == ProcessingStage.CANCELLED,
    )
}

/** Display name for a processing stage. */
internal fun processingStageLabel(stage: ProcessingStage?): String = when (stage) {
    null -> "Not processed"
    ProcessingStage.QUEUED -> "Queued"
    ProcessingStage.PROCESSING -> "Preparing"
    ProcessingStage.EXTRACTING_TEXT -> "Extracting text"
    ProcessingStage.RUNNING_OCR -> "Running OCR"
    ProcessingStage.CHUNKING -> "Chunking"
    ProcessingStage.COMPLETED -> "Extracted"
    ProcessingStage.NEEDS_REVIEW -> "Needs review"
    ProcessingStage.FAILED -> "Failed"
    ProcessingStage.CANCELLED -> "Cancelled"
}
