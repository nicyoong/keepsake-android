package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository
import kotlinx.coroutines.flow.first

/**
 * Startup recovery for processing work that was queued or interrupted when the process
 * died. Unique work keeps a second request from duplicating an attempt.
 */
class ReconcileProcessing(
    private val jobs: ProcessingJobRepository,
    private val scheduler: ProcessingScheduler,
) {
    suspend operator fun invoke(): Int {
        val pending = jobs.observeByStatus(ProcessingJobStatus.QUEUED).first() +
            jobs.observeByStatus(ProcessingJobStatus.RUNNING).first()
        val extraction = pending.filter { it.type == ProcessingJobType.EXTRACT }
        extraction.forEach { scheduler.schedule(it.documentId) }
        return extraction.size
    }
}
