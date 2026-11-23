package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links an event to one of its source documents. The primary key allows the same
 * document to appear more than once with different roles, so an original policy and a
 * renewal notice are both preserved. Evidence is copied here so each source keeps its
 * own proof span.
 */
@Entity(
    tableName = "event_documents",
    primaryKeys = ["eventId", "documentId", "role"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["documentId"])],
)
data class EventDocumentEntity(
    val eventId: String,
    val documentId: String,
    val role: String,
    val pageNumber: Int? = null,
    val chunkId: String? = null,
    val startOffset: Int? = null,
    val endOffset: Int? = null,
    val evidenceText: String? = null,
    val createdAt: Long,
)
