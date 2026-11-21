package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository

/**
 * Creates the one extraction job of a document, or requeues a finished one, then asks
 * the scheduler for background work. Calling it twice therefore does not duplicate work.
 */
class StartProcessing(
    private val jobs: ProcessingJobRepository,
    private val scheduler: ProcessingScheduler,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(documentId: String): String {
        val existing = jobs.latest(documentId, ProcessingJobType.EXTRACT)
        val at = now()
        val id = if (existing == null) {
            val created = jobId(documentId)
            jobs.create(
                ProcessingJob(
                    id = created,
                    documentId = documentId,
                    type = ProcessingJobType.EXTRACT,
                    status = ProcessingJobStatus.QUEUED,
                    createdAt = at,
                    updatedAt = at,
                ),
            )
            created
        } else {
            if (existing.status.isTerminal) jobs.restart(existing.id, at)
            existing.id
        }
        scheduler.schedule(documentId)
        return id
    }

    companion object {
        fun jobId(documentId: String) = "$documentId-extract"
    }
}
