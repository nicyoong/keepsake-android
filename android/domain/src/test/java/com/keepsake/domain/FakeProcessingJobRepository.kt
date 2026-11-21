package com.keepsake.domain

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory processing job store for domain tests. */
class FakeProcessingJobRepository : ProcessingJobRepository {
    private val jobs = MutableStateFlow<List<ProcessingJob>>(emptyList())

    fun seed(vararg entries: ProcessingJob) {
        jobs.value = entries.toList()
    }

    override suspend fun create(job: ProcessingJob): Boolean {
        if (jobs.value.any { it.id == job.id }) return false
        jobs.value = jobs.value + job
        return true
    }

    override suspend fun byId(id: String): ProcessingJob? = jobs.value.firstOrNull { it.id == id }

    override suspend fun latest(documentId: String, type: ProcessingJobType): ProcessingJob? =
        jobs.value.filter { it.documentId == documentId && it.type == type }
            .maxByOrNull { it.createdAt }

    override suspend fun updateProcessing(
        id: String,
        stage: ProcessingStage,
        status: ProcessingJobStatus,
        error: ProcessingError?,
        at: Long,
    ): Boolean {
        if (jobs.value.none { it.id == id }) return false
        jobs.value = jobs.value.map {
            if (it.id != id) it
            else it.copy(
                status = status,
                stage = stage.name,
                lastError = error?.detail,
                errorCategory = error?.category?.name,
                recoverable = error?.recoverable,
                startedAt = it.startedAt ?: at,
                completedAt = if (stage.isTerminal) at else null,
                updatedAt = at,
            )
        }
        return true
    }

    override suspend fun restart(id: String, at: Long): Boolean {
        if (jobs.value.none { it.id == id }) return false
        jobs.value = jobs.value.map {
            if (it.id != id) it
            else it.copy(
                status = ProcessingJobStatus.QUEUED,
                stage = "QUEUED",
                attemptCount = 0,
                startedAt = null,
                completedAt = null,
                lastError = null,
                errorCategory = null,
                recoverable = null,
                updatedAt = at,
            )
        }
        return true
    }

    override fun observeJobs(documentId: String): Flow<List<ProcessingJob>> =
        jobs.map { all -> all.filter { it.documentId == documentId } }

    override fun observeByStatus(status: ProcessingJobStatus): Flow<List<ProcessingJob>> =
        jobs.map { all -> all.filter { it.status == status } }

    override suspend fun updateStatus(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean {
        if (jobs.value.none { it.id == id }) return false
        jobs.value = jobs.value.map {
            if (it.id != id) it else it.copy(status = status, lastError = error, updatedAt = at)
        }
        return true
    }

    override suspend fun recordAttempt(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean {
        if (jobs.value.none { it.id == id }) return false
        jobs.value = jobs.value.map {
            if (it.id != id) it
            else it.copy(
                status = status,
                attemptCount = it.attemptCount + 1,
                lastError = error,
                updatedAt = at,
            )
        }
        return true
    }
}
