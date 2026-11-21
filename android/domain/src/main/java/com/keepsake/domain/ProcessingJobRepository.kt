package com.keepsake.domain

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingStage
import kotlinx.coroutines.flow.Flow

interface ProcessingJobRepository {
    /** Records a job once. False when a job with the same id is already stored. */
    suspend fun create(job: ProcessingJob): Boolean

    suspend fun byId(id: String): ProcessingJob?

    /** The newest job of one type for a document, or null when it was never queued. */
    suspend fun latest(documentId: String, type: ProcessingJobType): ProcessingJob?

    /** Queues a finished job again and clears its attempts, timings and error. */
    suspend fun restart(id: String, at: Long): Boolean

    /** Records a processing stage, its job status and a classified failure if any. */
    suspend fun updateProcessing(
        id: String,
        stage: ProcessingStage,
        status: ProcessingJobStatus,
        error: ProcessingError?,
        at: Long,
    ): Boolean

    /** Moves a job to a status without counting an attempt. False when it is unknown. */
    suspend fun updateStatus(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean

    fun observeJobs(documentId: String): Flow<List<ProcessingJob>>
    fun observeByStatus(status: ProcessingJobStatus): Flow<List<ProcessingJob>>

    suspend fun recordAttempt(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean
}
