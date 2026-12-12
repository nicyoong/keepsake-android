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
