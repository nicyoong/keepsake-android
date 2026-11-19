package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Links a document to an entity that was mentioned in it. */
@Entity(
    tableName = "document_entities",
    primaryKeys = ["documentId", "entityId"],
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = EntityRecord::class,
            parentColumns = ["id"],
            childColumns = ["entityId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["entityId"])],
)
data class DocumentEntityRelation(
    val documentId: String,
    val entityId: String,
    val mentionCount: Int,
    val confidence: Float,
    val createdAt: Long,
)
