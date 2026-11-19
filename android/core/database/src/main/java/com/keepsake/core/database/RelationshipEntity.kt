package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A directed relationship between two entities stated by a document, such as "works_at". */
@Entity(
    tableName = "relationships",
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
            childColumns = ["sourceEntityId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = EntityRecord::class,
            parentColumns = ["id"],
            childColumns = ["targetEntityId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["sourceEntityId"]),
        Index(value = ["targetEntityId"]),
    ],
)
data class RelationshipEntity(
    @PrimaryKey val id: String,
    val sourceEntityId: String,
    val targetEntityId: String,
    val documentId: String,
    val relationType: String,
    val confidence: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String,
    val version: Long,
)
