package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository
import kotlinx.coroutines.CancellationException

/** Runs one extraction attempt and commits the result, skipping a finished job. */
class ProcessingCoordinator(
    private val jobs: ProcessingJobRepository,
    private val extraction: DocumentExtraction,
    private val committer: ExtractionCommitter,
    private val recorder: ProcessingStateRecorder,
) {
    suspend fun process(
        documentId: String,
        onStage: suspend (ProcessingStage) -> Unit = {},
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
        val attempt = try {
            extraction.attempt(documentId) { next ->
                recorder.running(job, documentId, next)
                onStage(next)
            }
        } catch (e: CancellationException) {
            recorder.cancelled(job)
            throw e
        } catch (e: DocumentProcessingException) {
            return fail(job, e.error)
        } catch (e: Exception) {
            return fail(job, ProcessingError.Unknown(e.message))
        }
        if (attempt is ExtractionAttempt.Unavailable) return fail(job, attempt.error)
        recorder.running(job, documentId, ProcessingStage.CHUNKING)
        onStage(ProcessingStage.CHUNKING)
        val ready = attempt as ExtractionAttempt.Ready
        return try {
            committer.commit(job, documentId, ready.pages, ready.durationMillis)
        } catch (e: CancellationException) {
            recorder.cancelled(job)
            throw e
        } catch (e: Exception) {
            fail(job, ProcessingError.DatabaseFailure(e.message))
        }
    }

    private suspend fun fail(job: ProcessingJob, error: ProcessingError): ProcessingOutcome {
        recorder.failed(job, error)
        return ProcessingOutcome.Failed(error)
    }
}
