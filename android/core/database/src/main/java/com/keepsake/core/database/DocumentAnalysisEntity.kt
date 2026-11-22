package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Classification and review state of one document. [issuesJson] holds the validation
 * issues as JSON and never holds source text. [categoryStatus] records whether the user
 * confirmed or corrected the machine category.
 */
@Entity(
    tableName = "document_analysis",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DocumentAnalysisEntity(
    @PrimaryKey val documentId: String,
    val category: String,
    val categoryConfidence: String,
    val categoryMethod: String,
    val categoryStatus: String,
    val reviewRequired: Boolean,
    val issuesJson: String,
    val extractorVersion: String,
    val extractionVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
