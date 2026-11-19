package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "text_chunks",
    indices = [Index(value = ["documentId", "seq"]), Index(value = ["embeddingModel"])]
)
data class TextChunkEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val seq: Int,
    val page: Int?,
    val section: String?,
    val text: String,
    val charStart: Int,
    val charEnd: Int,
    val embeddingModel: String?,
)
