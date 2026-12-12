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
