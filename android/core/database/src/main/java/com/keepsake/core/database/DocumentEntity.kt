package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["contentHash"], unique = true),
        Index(value = ["state"]),
    ]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val contentHash: String,
    val name: String,
    val type: String,
    val createdAt: Long,
    val state: String,
    val summary: String?,
    val checksum: String?,
)
