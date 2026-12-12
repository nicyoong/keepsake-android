package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A normalized thing extracted from documents; [normalizedName] is the dedupe key. */
@Entity(
    tableName = "entities",
    indices = [
        Index(value = ["entityType", "normalizedName"], unique = true),
        Index(value = ["normalizedName"]),
        Index(value = ["entityType"]),
    ],
)
data class EntityRecord(
    @PrimaryKey val id: String,
    val entityType: String,
    val normalizedName: String,
    val canonicalName: String,
    val aliases: String,
    val confidence: Float,
    val metadata: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncStatus: String,
    val version: Long,
    val syncId: String? = null,
    val serverVersion: Long = 0L,
)
