package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One extracted metadata value, its evidence and its review state. */
@Entity(
    tableName = "extracted_fields",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class, parentColumns = ["id"], childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["documentId", "fieldName", "sequence"], unique = true)],
)
data class ExtractedFieldEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val fieldName: String,
    val label: String,
    val sequence: Int,
    val value: String,
    val normalizedValue: String,
    val currency: String?,
    val confidence: String,
    val method: String,
    val status: String,
    val pageNumber: Int?,
    val chunkId: String?,
    val startOffset: Int?,
    val endOffset: Int?,
    val evidenceText: String?,
    val extractionVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
