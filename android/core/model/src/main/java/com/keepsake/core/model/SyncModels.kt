package com.keepsake.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SyncOp(
    val id: String,
    val userId: String,
    val targetKind: TargetKind,
    val targetId: String,
    val op: OpKind,
    val vector: Map<String, Long> = emptyMap(),
    val checksum: String,
    val committedAt: Long,
)

@Serializable
enum class TargetKind { DOCUMENT, CHUNK, ENTITY, RELATION, TAG }

@Serializable
enum class OpKind { PUT, DELETE, PATCH }

/** Ingest progress snapshot for the WorkManager-driven pipeline. */
data class IngestProgress(
    val documentId: String,
    val state: com.keepsake.core.model.IngestState,
    val message: String? = null,
)
