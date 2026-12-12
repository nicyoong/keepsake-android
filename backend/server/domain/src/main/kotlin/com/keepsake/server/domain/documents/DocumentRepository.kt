package com.keepsake.server.domain.documents

import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID

/** Persistence seam for document metadata. Every read is scoped by owner. */
interface DocumentRepository {
    fun findById(ownerId: UUID, id: UUID): DocumentMetadata?

    fun findByClientId(ownerId: UUID, clientId: String): DocumentMetadata?

    fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<DocumentMetadata>

    fun save(document: DocumentMetadata): DocumentMetadata

    fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean
}
