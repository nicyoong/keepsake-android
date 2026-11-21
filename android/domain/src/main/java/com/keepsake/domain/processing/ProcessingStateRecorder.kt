package com.keepsake.domain.processing

import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository

/**
 * Writes one processing transition to the job and to the document together, so the two
 * can never disagree about whether a document is processing or finished.
 */
class ProcessingStateRecorder(
    private val documents: DocumentRepository,
    private val jobs: ProcessingJobRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun running(job: ProcessingJob, document: Document, stage: ProcessingStage) {
        val at = now()
        jobs.updateProcessing(job.id, stage, ProcessingJobStatus.RUNNING, null, at)
        documents.markState(document.id, IngestState.PARSING, at)
    }

    suspend fun completed(job: ProcessingJob, documentId: String, stage: ProcessingStage) {
        val at = now()
                jobs.updateProcessing(job.id, stage, ProcessingJobStatus.SUCCEEDED, null, at)
        documents.markState(documentId, IngestState.EXTRACTED, at)
    }

    suspend fun failed(job: ProcessingJob, error: ProcessingError) {
        val at = now()
        jobs.updateProcessing(job.id, ProcessingStage.FAILED, ProcessingJobStatus.FAILED, error, at)
        jobs.recordAttempt(job.id, ProcessingJobStatus.FAILED, error.detail, at)
        documents.markState(job.documentId, IngestState.FAILED, at)
    }

    suspend fun cancelled(job: ProcessingJob) {
        val at = now()
        jobs.updateProcessing(job.id, ProcessingStage.CANCELLED, ProcessingJobStatus.CANCELLED, ProcessingError.Cancelled, at)
        documents.markState(job.documentId, IngestState.READY, at)
    }
}
