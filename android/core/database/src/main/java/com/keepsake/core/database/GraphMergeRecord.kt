package com.keepsake.core.database

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The previous endpoints of an edge that a merge moved. */
@Serializable
internal data class MergeEdgePosition(
    val id: String,
    val sourceNodeId: String,
    val sourceNodeType: String,
    val targetNodeId: String,
    val targetNodeType: String,
)

/** A complete edge row dropped by a merge, kept so the merge can be undone. */
@Serializable
internal data class MergeEdgeRow(
    val id: String,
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
    val extractionMethod: String,
    val provenance: String,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String,
    val version: Long,
)

@Serializable
internal data class MergeRecord(
    val rewrites: List<MergeEdgePosition>,
    val dropped: List<MergeEdgeRow>,
)

/** JSON codec for the merge plan. Unknown keys are ignored so a newer plan stays readable. */
internal object MergeRecordCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(record: MergeRecord): String = json.encodeToString(MergeRecord.serializer(), record)

    fun decode(text: String): MergeRecord? =
        runCatching { json.decodeFromString(MergeRecord.serializer(), text) }.getOrNull()
}

internal fun RelationshipEntity.toMergeRow(): MergeEdgeRow = MergeEdgeRow(
    id = id,
    sourceNodeId = sourceNodeId,
    sourceNodeType = sourceNodeType,
    targetNodeId = targetNodeId,
    targetNodeType = targetNodeType,
    relationType = relationType,
    description = description,
    documentId = documentId,
    evidencePage = evidencePage,
    evidenceChunkId = evidenceChunkId,
    evidenceStart = evidenceStart,
    evidenceEnd = evidenceEnd,
    evidenceQuote = evidenceQuote,
    confidence = confidence,
    verificationStatus = verificationStatus,
    extractionMethod = extractionMethod,
    provenance = provenance,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    version = version,
)

internal fun MergeEdgeRow.toEntity(): RelationshipEntity = RelationshipEntity(
    id = id,
    sourceNodeId = sourceNodeId,
    sourceNodeType = sourceNodeType,
    targetNodeId = targetNodeId,
    targetNodeType = targetNodeType,
    relationType = relationType,
    description = description,
    documentId = documentId,
    evidencePage = evidencePage,
    evidenceChunkId = evidenceChunkId,
    evidenceStart = evidenceStart,
    evidenceEnd = evidenceEnd,
    evidenceQuote = evidenceQuote,
    confidence = confidence,
    verificationStatus = verificationStatus,
    extractionMethod = extractionMethod,
    provenance = provenance,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus,
    version = version,
)
