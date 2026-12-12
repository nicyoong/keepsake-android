package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncOperationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun enqueue(operation: SyncOperationEntity)

    @Query("SELECT * FROM sync_operations WHERE id = :id")
    suspend fun byId(id: String): SyncOperationEntity?

    @Query("SELECT * FROM sync_operations WHERE status = :status ORDER BY createdAt")
    fun observeByStatus(status: String): Flow<List<SyncOperationEntity>>

    @Query(
        "SELECT * FROM sync_operations WHERE status IN ('PENDING', 'FAILED') " +
            "ORDER BY localSequence, createdAt, id LIMIT :limit",
    )
    suspend fun nextBatch(limit: Int): List<SyncOperationEntity>

    @Query(
        "SELECT * FROM sync_operations WHERE entityType = :type AND entityId = :id " +
            "AND status IN ('PENDING', 'FAILED') ORDER BY localSequence DESC LIMIT 1",
    )
    suspend fun latestPending(type: String, id: String): SyncOperationEntity?

    @Query(
        "UPDATE sync_operations SET operationType = :operationType, payload = :payload, " +
            "baseServerVersion = :baseVersion, updatedAt = :at WHERE id = :id",
    )
    suspend fun coalesce(
        id: String,
        operationType: String,
        payload: String?,
        baseVersion: Long,
        at: Long,
    ): Int

    @Query("SELECT COUNT(*) FROM sync_operations WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query("SELECT COUNT(*) FROM sync_operations WHERE status IN ('PENDING', 'FAILED')")
    fun observeUnfinishedCount(): Flow<Int>

    @Query(
        "UPDATE sync_operations SET status = :status, attemptCount = attemptCount + 1, " +
            "lastError = :lastError, updatedAt = :updatedAt WHERE id = :id",
    )
    suspend fun recordAttempt(
        id: String,
        status: String,
        lastError: String?,
        updatedAt: Long,
    ): Int

    @Query("DELETE FROM sync_operations WHERE id = :id")
    suspend fun remove(id: String): Int

    @Query(
        "UPDATE sync_operations SET status = 'FAILED', attemptCount = attemptCount + 1, " +
            "errorCategory = :category, lastAttemptAt = :at, updatedAt = :at WHERE id = :id",
    )
    suspend fun failPermanently(id: String, category: String, at: Long): Int
}
