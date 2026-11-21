package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One unit of background work for a document, such as parsing, extraction or embedding.
 * [stage] is the finer grained processing stage, and the timestamps, error category and
 * recoverability are written by the document processing engine.
 */
@Entity(
    tableName = "processing_jobs",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["status"]),
        Index(value = ["createdAt"]),
    ],
)
data class ProcessingJobEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val jobType: String,
    val status: String,
    val attemptCount: Int,
    val maxAttempts: Int,
    val lastError: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val stage: String? = null,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val errorCategory: String? = null,
    val recoverable: Boolean? = null,
)
