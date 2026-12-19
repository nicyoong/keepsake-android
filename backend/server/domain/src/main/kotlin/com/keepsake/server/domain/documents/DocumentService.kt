package com.keepsake.server.domain.documents

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** The fields a client may send when it creates document metadata. */
data class CreateDocumentCommand(
    val clientId: String?,
    val title: String,
    val originalFilename: String,
    val mimeType: String,
    val fileSize: Long?,
    val documentType: DocumentType,
    val creationDate: LocalDate?,
    val lastModifiedAt: Instant?,
    val tags: List<String>,
)

/** A missing field is unchanged. An empty [tags] list clears the tags. */
data class UpdateDocumentCommand(
    val title: String?,
    val originalFilename: String?,
    val mimeType: String?,
    val fileSize: Long?,
    val documentType: DocumentType?,
    val creationDate: LocalDate?,
    val lastModifiedAt: Instant?,
    val processingStatus: ProcessingStatus?,
    val tags: List<String>?,
)

class DocumentService(
    private val documents: DocumentRepository,
    private val audit: AuditTrail = NoopAuditTrail,
) {

    fun create(ownerId: UUID, command: CreateDocumentCommand, now: Instant = Instant.now()): DocumentMetadata {
        val title = requireText(command.title, "title", 300)
        val filename = requireText(command.originalFilename, "originalFilename", 255)
        val mime = requireText(command.mimeType, "mimeType", 150)
        if (command.fileSize != null && command.fileSize < 0) {
            throw BadRequestException("VALIDATION_FAILED", "File size must not be negative")
        }
        val clientId = command.clientId?.trim()?.takeIf { it.isNotEmpty() }
        if (clientId != null && documents.findByClientId(ownerId, clientId) != null) {
            throw com.keepsake.server.common.ConflictException(
                "DOCUMENT_CLIENT_ID_CONFLICT",
                "A document with this client id already exists",
            )
        }
        val document = DocumentMetadata(
            id = UUID.randomUUID(),
            ownerId = ownerId,
            clientId = clientId,
            title = title,
            originalFilename = filename,
            mimeType = mime,
            fileSize = command.fileSize,
            documentType = command.documentType,
            creationDate = command.creationDate,
            lastModifiedAt = command.lastModifiedAt,
            processingStatus = ProcessingStatus.QUEUED,
            tags = normalizeTags(command.tags),
            createdAt = now,
            updatedAt = now,
        )
        return documents.save(document)
    }

    fun get(ownerId: UUID, id: UUID): DocumentMetadata =
        documents.findById(ownerId, id)
            ?: throw NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")

    /** Reads one document for a caller and records the access in the audit trail. */
    fun read(ownerId: UUID, id: UUID): DocumentMetadata {
        val document = get(ownerId, id)
        record(ownerId, "DOCUMENT_ACCESSED", id)
        return document
    }

    fun list(ownerId: UUID, page: Int, size: Int): com.keepsake.server.common.PageResult<DocumentMetadata> {
        if (page < 0) throw BadRequestException("VALIDATION_FAILED", "Page must not be negative")
        if (size !in 1..100) throw BadRequestException("VALIDATION_FAILED", "Size must be between 1 and 100")
        return documents.findAll(ownerId, page, size)
    }

    fun update(
        ownerId: UUID,
        id: UUID,
        command: UpdateDocumentCommand,
        now: Instant = Instant.now(),
    ): DocumentMetadata {
        val current = get(ownerId, id)
        val updated = current.copy(
            title = command.title?.let { requireText(it, "title", 300) } ?: current.title,
            originalFilename = command.originalFilename
                ?.let { requireText(it, "originalFilename", 255) } ?: current.originalFilename,
            mimeType = command.mimeType?.let { requireText(it, "mimeType", 150) } ?: current.mimeType,
            fileSize = command.fileSize ?: current.fileSize,
            documentType = command.documentType ?: current.documentType,
            creationDate = command.creationDate ?: current.creationDate,
            lastModifiedAt = command.lastModifiedAt ?: current.lastModifiedAt,
            processingStatus = command.processingStatus ?: current.processingStatus,
            tags = command.tags?.let { normalizeTags(it) } ?: current.tags,
            updatedAt = now,
            version = current.version + 1,
        )
        return documents.save(updated)
    }

    /** Marks the row as deleted. A second delete keeps the original timestamp. */
    fun softDelete(ownerId: UUID, id: UUID, now: Instant = Instant.now()): Boolean {
        get(ownerId, id)
        val deleted = documents.softDelete(ownerId, id, now)
        if (deleted) record(ownerId, "DOCUMENT_DELETED", id)
        return deleted
    }

    private fun record(ownerId: UUID, action: String, id: UUID) {
        audit.record(SecurityAuditEvent(accountId = ownerId, actorId = ownerId, action = action, resourceType = "DOCUMENT", resourceId = id.toString()))
    }

    private fun requireText(value: String, field: String, max: Int): String {
        val clean = value.trim()
        if (clean.isEmpty()) throw BadRequestException("VALIDATION_FAILED", "$field must not be blank")
        if (clean.length > max) {
            throw BadRequestException("VALIDATION_FAILED", "$field must be at most $max characters")
        }
        return clean
    }

    private fun normalizeTags(tags: List<String>): List<String> {
        val clean = tags.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.size > 32) {
            throw BadRequestException("VALIDATION_FAILED", "At most 32 tags are allowed")
        }
        if (clean.any { it.length > 50 }) {
            throw BadRequestException("VALIDATION_FAILED", "A tag must be at most 50 characters")
        }
        return clean.distinctBy { it.lowercase() }
    }
}
