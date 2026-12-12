package com.keepsake.server.domain.documents

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Document formats the Android app can import. The names match `DocType` in
 * `:core:model`, so a client record maps by name and not by an ordinal.
 */
enum class DocumentType { PDF, DOCX, XLSX, PPTX, TXT, MD, CSV, IMG }

/** Local processing state, matching `IngestState` in `:core:model`. */
enum class ProcessingStatus { QUEUED, PARSING, EXTRACTED, EMBEDDED, READY, FAILED }

/**
 * Server metadata for one document. The binary content stays on the device; only the
 * described fields are stored here. [clientId] is the Android record id when the row
 * was created on a device, and [id] is the server identity.
 */
data class DocumentMetadata(
    val id: UUID,
    val ownerId: UUID,
    val clientId: String?,
    val title: String,
    val originalFilename: String,
    val mimeType: String,
    val fileSize: Long?,
    val documentType: DocumentType,
    val creationDate: LocalDate?,
    val lastModifiedAt: Instant?,
    val processingStatus: ProcessingStatus,
    val tags: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
) {
    val isDeleted: Boolean get() = deletedAt != null
}
