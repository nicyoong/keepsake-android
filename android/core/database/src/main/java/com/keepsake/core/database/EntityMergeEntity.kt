package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A completed entity merge. The plan JSON holds the rewired and dropped edge ids. */
@Entity(
    tableName = "entity_merges",
    indices = [Index(value = ["targetEntityId"]), Index(value = ["status"])],
)
data class EntityMergeEntity(
    @PrimaryKey val id: String,
    val sourceEntityId: String,
    val targetEntityId: String,
    val sourceType: String,
    val sourceName: String,
    val targetName: String,
    val planJson: String,
    val status: String,
    val createdAt: Long,
    val undoneAt: Long? = null,
)
