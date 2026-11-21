package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Normalized text of one page. [source] is EMBEDDED or OCR and [text] is the coordinate
 * space that every chunk offset on this page refers to.
 */
@Entity(
    tableName = "extracted_pages",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["documentId", "pageNumber"], unique = true)],
)
data class ExtractedPageEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageNumber: Int,
    val text: String,
    val source: String,
    val confidence: Float?,
    val createdAt: Long,
)
