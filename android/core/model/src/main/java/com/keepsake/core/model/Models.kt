package com.keepsake.core.model

import kotlinx.serialization.Serializable

/** Document types supported in v1. */
@Serializable
enum class DocType {
    PDF, DOCX, XLSX, PPTX, TXT, MD, CSV, IMG;

    companion object {
        fun fromMime(mime: String): DocType? = when (mime.lowercase()) {
            "application/pdf" -> PDF
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> DOCX
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> XLSX
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> PPTX
            "text/plain" -> TXT
            "text/markdown" -> MD
            "text/csv" -> CSV
            "image/jpeg", "image/png" -> IMG
            else -> null
        }
    }
}

/** Ingestion state machine (see docs/07-ingestion.md). */
@Serializable
enum class IngestState {
    QUEUED, PARSING, EXTRACTED, EMBEDDED, READY, FAILED;

    val isFinal: Boolean
        get() = this == READY || this == FAILED
}

/**
 * One imported source document. [name] is the original file name; [title] is the
 * user-facing title, which defaults to the file name. Timestamps are UTC epoch
 * milliseconds and [deletedAt] is a tombstone marker for soft deletion.
 */
@Serializable
data class Document(
    val id: String,
    val contentHash: String,
    val name: String,
    val type: DocType,
    val createdAt: Long,
    val state: IngestState = IngestState.QUEUED,
    val summary: String? = null,
    val checksum: String? = null,
    val title: String = name,
    val mimeType: String = "",
    val fileSize: Long = 0L,
    val storagePath: String = "",
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
    val version: Long = 1L,
) {
    val isDeleted: Boolean
        get() = deletedAt != null
}

/** A bounded chunk of extracted text with a stable position. */
@Serializable
data class Chunk(
    val id: String,
    val documentId: String,
    val seq: Int,
    val page: Int?,
    val section: String?,
    val text: String,
    val charStart: Int = 0,
    val charEnd: Int = 0,
    val embeddingModel: String? = null,
    val createdAt: Long = 0L,
)

/** One background processing job for a document. */
@Serializable
data class ProcessingJob(
    val id: String,
    val documentId: String,
    val type: ProcessingJobType,
    val status: ProcessingJobStatus,
    val attemptCount: Int = 0,
    val maxAttempts: Int = 3,
    val lastError: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val stage: String? = null,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val errorCategory: String? = null,
    val recoverable: Boolean? = null,
)

/** Normalized entity kinds. */
@Serializable
enum class EntityKind {
    PERSON, ORG, DATE, AMOUNT, LOCATION, PRODUCT, EVENT, ASSET, FINANCIAL_ACCOUNT, CUSTOM, GENERIC
}

/** A normalized, canonical entity. */
@Serializable
data class Entity(
    val id: String,
    val kind: EntityKind,
    val canonicalName: String,
    val aliases: List<String> = emptyList(),
    val confidence: Float = 1.0f,
    val createdAt: Long = 0L,
)

/** A user defined tag that can be applied to documents. */
@Serializable
data class Tag(
    val id: String,
    val name: String,
    val createdAt: Long = 0L,
)

/** A precise location within a chunk that serves as evidence. */
@Serializable
data class Span(
    val id: String,
    val chunkId: String,
    val start: Int,
    val end: Int,
    val kind: SpanKind,
    val entityRef: String? = null,
)

/** Kinds of span. */
@Serializable
enum class SpanKind { ENTITY, CLAIM, EVIDENCE }

/** A directed relation between two entities. */
@Serializable
data class Relation(
    val id: String,
    val headEntityId: String,
    val tailEntityId: String,
    val type: String,
    val confidence: Float = 1.0f,
    val sourceChunkIds: List<String> = emptyList(),
)

/** One asserted statement in an answer. */
@Serializable
data class Claim(
    val id: String,
    val text: String,
    val confidence: Float,
)

/** The citation that grounds a claim to a specific evidence span. */
@Serializable
data class Citation(
    val claimId: String,
    val spanId: String,
    val resolved: Boolean = true,
)

/** A complete grounded answer. */
@Serializable
data class Answer(
    val question: String,
    val claims: List<Claim>,
    val citations: List<Citation>,
)
