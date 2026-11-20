package com.keepsake.domain

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import kotlinx.coroutines.flow.Flow

interface ProcessingJobRepository {
    /** Records a job once. False when a job with the same id is already stored. */
    suspend fun create(job: ProcessingJob): Boolean

    suspend fun byId(id: String): ProcessingJob?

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
