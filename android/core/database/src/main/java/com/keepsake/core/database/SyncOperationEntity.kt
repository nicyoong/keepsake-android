package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One queued change waiting to reach the server. The outbox is append only until an
 * operation completes, so local writes never depend on the network.
 */
@Entity(
    tableName = "sync_operations",
    indices = [
        Index(value = ["status", "createdAt"]),
        Index(value = ["entityType", "entityId"]),
    ],
)
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operationType: String,
    val payload: String?,
    val attemptCount: Int,
    val status: String,
    val lastError: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val syncId: String = "",
    val payloadVersion: Int = 1,
    val baseServerVersion: Long = 0L,
    val localSequence: Long = createdAt,
    val deviceId: String = "",
    val lastAttemptAt: Long? = null,
    val errorCategory: String? = null,
)
