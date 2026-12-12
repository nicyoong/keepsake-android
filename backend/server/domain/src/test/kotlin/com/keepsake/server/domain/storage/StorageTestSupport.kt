package com.keepsake.server.domain.storage

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import java.time.Instant
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

class FakeDocuments : DocumentRepository {
    val rows = mutableMapOf<UUID, DocumentMetadata>()

    fun add(ownerId: UUID, id: UUID = UUID.randomUUID()): DocumentMetadata {
        val document = DocumentMetadata(
            id = id, ownerId = ownerId, clientId = null, title = "Lease",
            originalFilename = "lease.pdf", mimeType = "application/pdf", fileSize = 16,
            documentType = DocumentType.PDF, creationDate = LocalDate.of(2026, 1, 1),
            lastModifiedAt = null, processingStatus = ProcessingStatus.READY, tags = emptyList(),
            createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH,
        )
        rows[id] = document
