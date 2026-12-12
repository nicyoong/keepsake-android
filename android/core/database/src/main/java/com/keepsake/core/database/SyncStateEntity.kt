package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row for the local sync cursor and the last acknowledged state. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val id: Int = 1,
    val accountId: String? = null,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val cursor: String? = null,
    val lastSuccessAt: Long? = null,
    val state: String = "NEVER_SYNCED",
    val lastErrorCategory: String? = null,
)
