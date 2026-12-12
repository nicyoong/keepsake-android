package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One stored source document. [name] is the original file name, [title] starts as that
 * name, [type] is the ERD document type and [state] the ingestion state. Timestamps are
 * UTC epoch milliseconds, [deletedAt] is the tombstone marker and [version] increments on
 * every local change so sync can detect divergence.
 */
@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["contentHash"]),
        Index(value = ["createdAt"]),
        Index(value = ["state"]),
        Index(value = ["syncStatus"]),
    ],
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val contentHash: String,
    val name: String,
    val title: String,
    val mimeType: String,
    val fileSize: Long,
    val storagePath: String,
    val type: String,
    val state: String,
    val summary: String?,
    val checksum: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncStatus: String,
    val version: Long,
    val syncId: String? = null,
    val serverVersion: Long = 0L,
)
