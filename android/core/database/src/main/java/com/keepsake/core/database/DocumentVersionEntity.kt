package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One stored revision of a document. Versions are unique per document number. */
@Entity(
    tableName = "document_versions",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["documentId", "versionNumber"], unique = true)],
)
data class DocumentVersionEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val versionNumber: Int,
    val contentHash: String,
    val storagePath: String,
    val fileSize: Long,
    val note: String?,
    val createdAt: Long,
)
