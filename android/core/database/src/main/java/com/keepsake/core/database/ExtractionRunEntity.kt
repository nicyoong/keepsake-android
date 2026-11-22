package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One analysis attempt, kept as extraction history including failures. */
@Entity(
    tableName = "extraction_runs",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["documentId", "extractionVersion"], unique = true),
        Index(value = ["documentId"]),
    ],
)
data class ExtractionRunEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val extractionVersion: Int,
    val extractorVersion: String,
    val status: String,
    val fieldCount: Int,
    val eventCount: Int,
    val entityCount: Int,
    val errorCategory: String?,
    val startedAt: Long,
    val completedAt: Long,
)
