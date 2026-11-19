package com.keepsake.domain.usecase

import com.keepsake.core.model.ProcessingJob
import com.keepsake.domain.ProcessingJobRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Observes the work still running for one document, so progress UI shows only
 * jobs the pipeline has not finished yet.
 */
class ObserveProcessingJobs(private val jobs: ProcessingJobRepository) {
    operator fun invoke(documentId: String): Flow<List<ProcessingJob>> =
        jobs.observeJobs(documentId).map { all -> all.filterNot { it.status.isTerminal } }
}
