package com.keepsake.server.api.documents

import com.keepsake.server.domain.documents.CreateDocumentCommand
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import com.keepsake.server.domain.documents.UpdateDocumentCommand
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CreateDocumentRequest(
    @field:NotBlank @field:Size(max = 300) val title: String,
    @field:NotBlank @field:Size(max = 255) val originalFilename: String,
    @field:NotBlank @field:Size(max = 150) val mimeType: String,
    @field:PositiveOrZero val fileSize: Long? = null,
    @field:NotNull val documentType: DocumentType,
    val creationDate: LocalDate? = null,
    val lastModifiedAt: Instant? = null,
    @field:Size(max = 32) val tags: List<@Size(max = 50) String> = emptyList(),
    @field:Size(max = 120) val clientId: String? = null,
) {
    fun toCommand() = CreateDocumentCommand(
        clientId = clientId,
        title = title,
        originalFilename = originalFilename,
        mimeType = mimeType,
        fileSize = fileSize,
        documentType = documentType,
        creationDate = creationDate,
        lastModifiedAt = lastModifiedAt,
        tags = tags,
    )
}

data class UpdateDocumentRequest(
    @field:Size(max = 300) val title: String? = null,
    @field:Size(max = 255) val originalFilename: String? = null,
    @field:Size(max = 150) val mimeType: String? = null,
    @field:PositiveOrZero val fileSize: Long? = null,
    val documentType: DocumentType? = null,
    val creationDate: LocalDate? = null,
    val lastModifiedAt: Instant? = null,
    val processingStatus: ProcessingStatus? = null,
    @field:Size(max = 32) val tags: List<@Size(max = 50) String>? = null,
) {
    fun toCommand() = UpdateDocumentCommand(
        title = title,
        originalFilename = originalFilename,
        mimeType = mimeType,
        fileSize = fileSize,
        documentType = documentType,
        creationDate = creationDate,
        lastModifiedAt = lastModifiedAt,
        processingStatus = processingStatus,
        tags = tags,
    )
}

/**
 * Server managed fields ([processingStatus], timestamps, version) are separate from the
 * client supplied metadata. The server identity is [id]; [clientId] keeps the Android id.
 */
data class DocumentResponse(
    val id: UUID,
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
    val version: Long,
) {
    companion object {
        fun from(document: DocumentMetadata) = DocumentResponse(
            id = document.id,
            clientId = document.clientId,
            title = document.title,
            originalFilename = document.originalFilename,
            mimeType = document.mimeType,
            fileSize = document.fileSize,
            documentType = document.documentType,
            creationDate = document.creationDate,
            lastModifiedAt = document.lastModifiedAt,
            processingStatus = document.processingStatus,
            tags = document.tags,
            createdAt = document.createdAt,
            updatedAt = document.updatedAt,
            version = document.version,
        )
    }
}
