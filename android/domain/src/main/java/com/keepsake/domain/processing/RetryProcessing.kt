package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository

/** Queues a finished processing job again and asks for a new background attempt. */
class RetryProcessing(
    private val jobs: ProcessingJobRepository,
    private val scheduler: ProcessingScheduler,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(documentId: String): Boolean {
        val job = jobs.latest(documentId, ProcessingJobType.EXTRACT) ?: return false
        if (!job.status.isTerminal) return false
        if (!jobs.restart(job.id, now())) return false
        scheduler.schedule(documentId)
        return true
    }
}
