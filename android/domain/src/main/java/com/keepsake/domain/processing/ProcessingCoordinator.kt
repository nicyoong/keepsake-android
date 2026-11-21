package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository

/** Runs one extraction attempt and commits the result, skipping a finished job. */
class ProcessingCoordinator(
    private val jobs: ProcessingJobRepository,
    private val extraction: DocumentExtraction,
    private val committer: ExtractionCommitter,
    private val recorder: ProcessingStateRecorder,
) {
    suspend fun process(
        documentId: String,
        onStage: (ProcessingStage) -> Unit = {},
    ): ProcessingOutcome {
        val job = jobs.latest(documentId, ProcessingJobType.EXTRACT)
            ?: return ProcessingOutcome.Failed(ProcessingError.Unknown("no extraction job"))
        if (job.stage == ProcessingStage.COMPLETED.name ||
            job.stage == ProcessingStage.NEEDS_REVIEW.name
        ) {
            return ProcessingOutcome.Skipped
        }
        recorder.running(job, documentId, ProcessingStage.PROCESSING)
        onStage(ProcessingStage.PROCESSING)
        val attempt = extraction.attempt(documentId) { next ->
            recorder.running(job, documentId, next)
            onStage(next)
        }
        if (attempt is ExtractionAttempt.Unavailable) {
            return ProcessingOutcome.Failed(attempt.error)
        }
        recorder.running(job, documentId, ProcessingStage.CHUNKING)
        onStage(ProcessingStage.CHUNKING)
        val ready = attempt as ExtractionAttempt.Ready
        return committer.commit(job, documentId, ready.pages, ready.durationMillis)
    }
}
