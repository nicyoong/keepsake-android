package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * One durable binary transfer. The row is the source of truth for resume, so process
 * death loses no completed part. [remoteDocumentId] is the synchronized UUID.
 */
@Entity(
    tableName = "local_transfers",
    indices = [Index("documentId"), Index(value = ["state", "updatedAt"])],
)
data class LocalTransferEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val direction: String,
    val state: String,
    val remoteDocumentId: String,
    val versionNumber: Int?,
    val sessionId: String?,
    val filename: String,
    val mimeType: String,
    val expectedSize: Long,
    val sha256: String,
    val partSize: Long,
    val expectedParts: Int,
    val bytesTransferred: Long,
    val attemptCount: Int,
    val lastError: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "transfer_parts",
    primaryKeys = ["transferId", "partNumber"],
    indices = [Index("transferId")],
)
data class TransferPartEntity(
    val transferId: String,
    val partNumber: Int,
    val size: Long,
    val sha256: String,
    val etag: String,
    val createdAt: Long,
)

@Dao
interface LocalTransferDao {
    @Query(
        "SELECT * FROM local_transfers WHERE state IN ('PENDING','UPLOADING','DOWNLOADING','VERIFYING') " +
            "ORDER BY createdAt LIMIT :limit",
    )
    suspend fun active(limit: Int): List<LocalTransferEntity>

    @Query("SELECT * FROM local_transfers WHERE id = :id")
    suspend fun byId(id: String): LocalTransferEntity?

    @Query("SELECT * FROM local_transfers ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<LocalTransferEntity>

    @Query(
        "SELECT count(*) FROM local_transfers " +
            "WHERE state IN ('PENDING','UPLOADING','DOWNLOADING','VERIFYING')",
    )
    fun observeActiveCount(): Flow<Int>
