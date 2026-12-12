package com.keepsake.server.domain.documents

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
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

class DocumentService(private val documents: DocumentRepository) {

    fun create(ownerId: UUID, command: CreateDocumentCommand, now: Instant = Instant.now()): DocumentMetadata {
        val title = requireText(command.title, "title", 300)
        val filename = requireText(command.originalFilename, "originalFilename", 255)
        val mime = requireText(command.mimeType, "mimeType", 150)
        if (command.fileSize != null && command.fileSize < 0) {
            throw BadRequestException("VALIDATION_FAILED", "File size must not be negative")
        }
        val clientId = command.clientId?.trim()?.takeIf { it.isNotEmpty() }
        if (clientId != null && documents.findByClientId(ownerId, clientId) != null) {
