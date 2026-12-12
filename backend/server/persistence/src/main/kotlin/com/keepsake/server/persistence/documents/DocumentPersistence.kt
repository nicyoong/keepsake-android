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
