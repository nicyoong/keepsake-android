package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcessingJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProcessingJobEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: ProcessingJobEntity): Long

    @Query("SELECT * FROM processing_jobs WHERE id = :id")
    suspend fun byId(id: String): ProcessingJobEntity?

    @Query("SELECT * FROM processing_jobs WHERE documentId = :documentId ORDER BY createdAt")
    fun observeForDocument(documentId: String): Flow<List<ProcessingJobEntity>>

    @Query(
        "SELECT * FROM processing_jobs WHERE documentId = :documentId AND jobType = :jobType " +
            "ORDER BY createdAt DESC LIMIT 1",
    )
    suspend fun latestForDocument(documentId: String, jobType: String): ProcessingJobEntity?

    @Query(
        "UPDATE processing_jobs SET status = :status, stage = :stage, attemptCount = 0, " +
            "startedAt = NULL, completedAt = NULL, lastError = NULL, errorCategory = NULL, " +
            "recoverable = NULL, updatedAt = :at WHERE id = :id",
    )
    suspend fun restart(id: String, status: String, stage: String, at: Long): Int

    @Query(
        "UPDATE processing_jobs SET status = :status, stage = :stage, lastError = :error, " +
            "errorCategory = :category, recoverable = :recoverable, " +
            "startedAt = COALESCE(startedAt, :at), completedAt = :completedAt, " +
            "updatedAt = :at WHERE id = :id",
    )
    suspend fun updateProcessing(
        id: String,
        status: String,
        stage: String,
        error: String?,
        category: String?,
        recoverable: Boolean?,
        completedAt: Long?,
        at: Long,
    ): Int

    @Query("SELECT * FROM processing_jobs WHERE status = :status ORDER BY createdAt")
    fun observeByStatus(status: String): Flow<List<ProcessingJobEntity>>

    @Query("SELECT COUNT(*) FROM processing_jobs WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query(
        "UPDATE processing_jobs SET status = :status, lastError = :lastError, " +
            "updatedAt = :updatedAt WHERE id = :id",
    )
    suspend fun updateStatus(
        id: String,
        status: String,
        lastError: String?,
        updatedAt: Long,
    ): Int

    @Query(
        "UPDATE processing_jobs SET status = :status, attemptCount = attemptCount + :attempts, " +
            "lastError = :lastError, updatedAt = :updatedAt WHERE id = :id",
    )
    suspend fun recordAttempt(
        id: String,
        status: String,
        attempts: Int,
        lastError: String?,
        updatedAt: Long,
    ): Int
}
