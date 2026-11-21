package com.keepsake.core.database

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomProcessingJobRepository @Inject constructor(
    private val dao: ProcessingJobDao,
) : ProcessingJobRepository {

    override suspend fun create(job: ProcessingJob): Boolean =
        dao.insertIfAbsent(job.toEntity()) != -1L

    override suspend fun byId(id: String): ProcessingJob? = dao.byId(id)?.toModel()

    override suspend fun latest(documentId: String, type: ProcessingJobType): ProcessingJob? =
        dao.latestForDocument(documentId, type.name)?.toModel()

    override suspend fun restart(id: String, at: Long): Boolean =
        dao.restart(id, ProcessingJobStatus.QUEUED.name, ProcessingStage.QUEUED.name, at) > 0

    override suspend fun updateProcessing(
        id: String,
        stage: ProcessingStage,
        status: ProcessingJobStatus,
        error: ProcessingError?,
        at: Long,
    ): Boolean = dao.updateProcessing(
        id = id,
        status = status.name,
        stage = stage.name,
        error = error?.detail,
        category = error?.category?.name,
        recoverable = error?.recoverable,
        completedAt = if (stage.isTerminal) at else null,
        at = at,
    ) > 0

    override fun observeJobs(documentId: String): Flow<List<ProcessingJob>> =
        dao.observeForDocument(documentId).map { jobs -> jobs.map { it.toModel() } }

    override fun observeByStatus(status: ProcessingJobStatus): Flow<List<ProcessingJob>> =
        dao.observeByStatus(status.name).map { jobs -> jobs.map { it.toModel() } }

    override suspend fun updateStatus(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean = dao.updateStatus(id, status.name, error, at) > 0

    override suspend fun recordAttempt(
        id: String,
        status: ProcessingJobStatus,
        error: String?,
        at: Long,
    ): Boolean = dao.recordAttempt(id, status.name, 1, error, at) > 0
}

private fun ProcessingJob.toEntity(): ProcessingJobEntity = ProcessingJobEntity(
    id = id,
    documentId = documentId,
    jobType = type.name,
    status = status.name,
    attemptCount = attemptCount,
    maxAttempts = maxAttempts,
    lastError = lastError,
    createdAt = createdAt,
    updatedAt = updatedAt,
    stage = stage,
    startedAt = startedAt,
    completedAt = completedAt,
    errorCategory = errorCategory,
    recoverable = recoverable,
)

private fun ProcessingJobEntity.toModel(): ProcessingJob = ProcessingJob(
    id = id,
    documentId = documentId,
    type = ProcessingJobType.valueOf(jobType),
    status = ProcessingJobStatus.valueOf(status),
    attemptCount = attemptCount,
    maxAttempts = maxAttempts,
    lastError = lastError,
    createdAt = createdAt,
    updatedAt = updatedAt,
    stage = stage,
    startedAt = startedAt,
    completedAt = completedAt,
    errorCategory = errorCategory,
    recoverable = recoverable,
)
