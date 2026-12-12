package com.keepsake.server.persistence.documents

import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "documents")
class DocumentJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "client_id") var clientId: String? = null,
    @Column(nullable = false) var title: String = "",
    @Column(name = "original_filename", nullable = false) var originalFilename: String = "",
    @Column(name = "mime_type", nullable = false) var mimeType: String = "",
    @Column(name = "file_size") var fileSize: Long? = null,
    @Column(name = "document_type", nullable = false) var documentType: String = DocumentType.PDF.name,
    @Column(name = "creation_date") var creationDate: LocalDate? = null,
    @Column(name = "last_modified_at") var lastModifiedAt: Instant? = null,
    @Column(name = "processing_status", nullable = false) var processingStatus: String = ProcessingStatus.QUEUED.name,
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") var tags: List<String> = emptyList(),
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
    @Column(nullable = false) var version: Long = 0,
)

interface DocumentJpaRepository : JpaRepository<DocumentJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): DocumentJpaEntity?

    fun findByOwnerIdAndClientIdAndDeletedAtIsNull(ownerId: UUID, clientId: String): DocumentJpaEntity?

    fun findAllByOwnerIdAndDeletedAtIsNull(ownerId: UUID, pageable: PageRequest): org.springframework.data.domain.Page<DocumentJpaEntity>
}

@Component
class JpaDocumentRepository(private val rows: DocumentJpaRepository) : DocumentRepository {

    override fun findById(ownerId: UUID, id: UUID): DocumentMetadata? =
        rows.findByIdAndOwnerId(id, ownerId)?.takeIf { it.deletedAt == null }?.toDomain()

    override fun findByClientId(ownerId: UUID, clientId: String): DocumentMetadata? =
        rows.findByOwnerIdAndClientIdAndDeletedAtIsNull(ownerId, clientId)?.toDomain()

    override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<DocumentMetadata> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
        val result = rows.findAllByOwnerIdAndDeletedAtIsNull(ownerId, pageable)
        return PageResult(result.content.map { it.toDomain() }, page, size, result.totalElements)
    }

    override fun save(document: DocumentMetadata): DocumentMetadata = rows.save(document.toEntity()).toDomain()

    override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
        val row = rows.findByIdAndOwnerId(id, ownerId) ?: return false
        if (row.deletedAt == null) {
            row.deletedAt = at
            row.updatedAt = at
            rows.save(row)
        }
        return true
    }
}

private fun DocumentJpaEntity.toDomain() = DocumentMetadata(
    id = id,
    ownerId = ownerId,
    clientId = clientId,
    title = title,
    originalFilename = originalFilename,
    mimeType = mimeType,
    fileSize = fileSize,
    documentType = DocumentType.valueOf(documentType),
    creationDate = creationDate,
    lastModifiedAt = lastModifiedAt,
    processingStatus = ProcessingStatus.valueOf(processingStatus),
    tags = tags.toList(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)

private fun DocumentMetadata.toEntity() = DocumentJpaEntity(
    id = id,
    ownerId = ownerId,
    clientId = clientId,
    title = title,
    originalFilename = originalFilename,
    mimeType = mimeType,
    fileSize = fileSize,
    documentType = documentType.name,
    creationDate = creationDate,
    lastModifiedAt = lastModifiedAt,
    processingStatus = processingStatus.name,
    tags = tags.toList(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)
