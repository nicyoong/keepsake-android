package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One directed graph edge. Endpoints are polymorphic, so [sourceNodeType] and
 * [targetNodeType] are stored next to the ids instead of relying on a foreign key to one
 * table. Referential integrity is enforced by [GraphIntegrityRepository] and by deleting
 * edges that mention a document node when that document is removed. [documentId] is the
 * document that states the edge and cascades when the row is physically deleted.
 */
@Entity(
    tableName = "graph_relationships",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sourceNodeId"]),
        Index(value = ["targetNodeId"]),
        Index(value = ["relationType"]),
        Index(value = ["documentId"]),
        Index(value = ["verificationStatus"]),
        Index(value = ["sourceNodeId", "targetNodeId", "relationType"], unique = true),
    ],
)
data class RelationshipEntity(
    @PrimaryKey val id: String,
    val sourceNodeId: String,
    val sourceNodeType: String,
    val targetNodeId: String,
    val targetNodeType: String,
    val relationType: String,
    val description: String? = null,
    val documentId: String? = null,
    val evidencePage: Int? = null,
    val evidenceChunkId: String? = null,
    val evidenceStart: Int? = null,
    val evidenceEnd: Int? = null,
    val evidenceQuote: String? = null,
    val confidence: Float,
    val verificationStatus: String,
    val extractionMethod: String = "RULE",
    val provenance: String = "MACHINE",
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "LOCAL",
    val version: Long = 1L,
    val syncId: String? = null,
    val serverVersion: Long = 0L,
)
