package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A rejected local change and the server state it was compared with. */
@Entity(
    tableName = "sync_conflicts",
    indices = [Index(value = ["status", "createdAt"]), Index(value = ["resourceType", "resourceId"])],
)
data class SyncConflictEntity(
    @PrimaryKey val id: String,
    val resourceType: String,
    val resourceId: String,
    val localPayload: String,
    val serverPayload: String,
    val baseVersion: Long,
    val serverVersion: Long,
    val changedFields: String,
    val status: String = "OPEN",
    val createdAt: Long,
)
