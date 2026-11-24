package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One significant graph change. Detail is a short code, never document text. */
@Entity(
    tableName = "graph_audit",
    indices = [Index(value = ["entityId"]), Index(value = ["action"]), Index(value = ["createdAt"])],
)
data class GraphAuditEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val detail: String?,
    val createdAt: Long,
)
