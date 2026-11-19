package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "entities",
    indices = [Index(value = ["canonicalName"]), Index(value = ["kind"])]
)
data class EntityRecord(
    @PrimaryKey val id: String,
    val kind: String,
    val canonicalName: String,
    val aliases: String,
    val confidence: Float,
    val createdAt: Long,
)

@Entity(
    tableName = "tags",
)
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(
    tableName = "tagging",
    primaryKeys = ["tagId", "targetType", "targetId"]
)
data class TaggingEntity(
    val tagId: String,
    val targetType: String,
    val targetId: String,
)

@Entity(
    tableName = "relations",
    indices = [Index(value = ["headEntityId"]), Index(value = ["tailEntityId"])]
)
data class RelationEntity(
    @PrimaryKey val id: String,
    val headEntityId: String,
    val tailEntityId: String,
    val type: String,
    val confidence: Float,
    val sourceChunkIds: String,
)
