package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A bounded piece of extracted text. [seq] is the chunk index inside the document,
 * [text] is the extracted content and [charStart] and [charEnd] are offsets into it.
 */
@Entity(
    tableName = "text_chunks",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["documentId", "seq"], unique = true),
        Index(value = ["embeddingModel"]),
    ],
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
    val createdAt: Long,
)
