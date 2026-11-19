package com.keepsake.domain

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import kotlinx.coroutines.flow.Flow

interface ProcessingJobRepository {
    fun observeJobs(documentId: String): Flow<List<ProcessingJob>>
    fun observeByStatus(status: ProcessingJobStatus): Flow<List<ProcessingJob>>

    suspend fun recordAttempt(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean
}
