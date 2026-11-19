package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tagging",
    primaryKeys = ["tagId", "targetType", "targetId"]
)
data class TaggingEntity(
    val tagId: String,
    val targetType: String,
    val targetId: String,
)
