package com.keepsake.server.persistence.storage

import com.keepsake.server.common.ConflictException
import com.keepsake.server.domain.storage.DocumentState
import com.keepsake.server.domain.storage.DocumentVersion
import com.keepsake.server.domain.storage.DownloadSession
import com.keepsake.server.domain.storage.StorageQuota
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.StorageTransactions
import com.keepsake.server.domain.storage.UploadPart
import com.keepsake.server.domain.storage.UploadSession
import com.keepsake.server.domain.storage.UploadState
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.LockModeType
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Entity
@Table(name = "stored_document")
class StoredDocumentJpaEntity(
    @Id @Column(name = "document_id") var documentId: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "storage_state", nullable = false) var storageState: String = DocumentState.LOCAL_ONLY.name,
    @Column(name = "current_version_id") var currentVersionId: UUID? = null,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "document_version")
class DocumentVersionJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "document_id", nullable = false) var documentId: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "version_number", nullable = false) var versionNumber: Int = 1,
    @Column(name = "object_key", nullable = false) var objectKey: String = "",
    @Column(name = "storage_provider", nullable = false) var storageProvider: String = "",
    @Column(name = "original_filename", nullable = false) var originalFilename: String = "",
    @Column(name = "mime_type", nullable = false) var mimeType: String = "",
    @Column(name = "file_size", nullable = false) var fileSize: Long = 0,
    @Column(nullable = false) var sha256: String = "",
    @Column(name = "encryption_algorithm", nullable = false) var encryptionAlgorithm: String = "",
    @Column(nullable = false) var state: String = DocumentState.AVAILABLE.name,
    @Column(name = "device_id") var deviceId: String? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
)

@Entity
@Table(name = "upload_session")
class UploadSessionJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "document_id", nullable = false) var documentId: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "device_id") var deviceId: String? = null,
    @Column(name = "expected_size", nullable = false) var expectedSize: Long = 0,
    @Column(name = "expected_sha256", nullable = false) var expectedSha256: String = "",
    @Column(name = "mime_type", nullable = false) var mimeType: String = "",
    @Column(name = "original_filename", nullable = false) var originalFilename: String = "",
    @Column(name = "part_size", nullable = false) var partSize: Long = 0,
    @Column(name = "expected_parts", nullable = false) var expectedParts: Int = 0,
    @Column(nullable = false) var state: String = UploadState.ACTIVE.name,
    @Column(name = "object_key", nullable = false) var objectKey: String = "",
    @Column(name = "provider_upload_id", nullable = false) var providerUploadId: String = "",
    @Column(name = "storage_provider", nullable = false) var storageProvider: String = "",
    @Column(name = "encryption_algorithm", nullable = false) var encryptionAlgorithm: String = "",
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.EPOCH,
    @Column(name = "completed_version_id") var completedVersionId: UUID? = null,
)

@Entity
@Table(name = "upload_part")
class UploadPartJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "session_id", nullable = false) var sessionId: UUID = UUID.randomUUID(),
    @Column(name = "part_number", nullable = false) var partNumber: Int = 1,
    @Column(name = "plain_size", nullable = false) var plainSize: Long = 0,
    @Column(name = "stored_size", nullable = false) var storedSize: Long = 0,
    @Column(nullable = false) var sha256: String = "",
    @Column(nullable = false) var etag: String = "",
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "download_session")
class DownloadSessionJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "document_id", nullable = false) var documentId: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "version_id", nullable = false) var versionId: UUID = UUID.randomUUID(),
    @Column(name = "device_id") var deviceId: String? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "storage_quota")
class StorageQuotaJpaEntity(
    @Id @Column(name = "owner_id") var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "max_bytes", nullable = false) var maxBytes: Long = 0,
    @Column(name = "used_bytes", nullable = false) var usedBytes: Long = 0,
    @Column(name = "reserved_bytes", nullable = false) var reservedBytes: Long = 0,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "storage_reservation")
class StorageReservationJpaEntity(
    @Id @Column(name = "upload_session_id") var uploadSessionId: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var bytes: Long = 0,
    @Column(nullable = false) var state: String = "RESERVED",
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
)

interface StoredDocumentJpaRepository : JpaRepository<StoredDocumentJpaEntity, UUID>
interface DocumentVersionJpaRepository : JpaRepository<DocumentVersionJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): DocumentVersionJpaEntity?
    fun findTopByOwnerIdAndDocumentIdOrderByVersionNumberDesc(ownerId: UUID, documentId: UUID): DocumentVersionJpaEntity?
    fun findAllByOwnerIdAndDocumentIdOrderByVersionNumberAsc(ownerId: UUID, documentId: UUID): List<DocumentVersionJpaEntity>
}
interface UploadSessionJpaRepository : JpaRepository<UploadSessionJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): UploadSessionJpaEntity?
    fun findFirstByOwnerIdAndDocumentIdAndExpectedSizeAndExpectedSha256AndState(
        ownerId: UUID, documentId: UUID, expectedSize: Long, expectedSha256: String, state: String,
    ): UploadSessionJpaEntity?
    fun findAllByState(state: String): List<UploadSessionJpaEntity>
}
interface UploadPartJpaRepository : JpaRepository<UploadPartJpaEntity, UUID> {
    fun findAllBySessionIdOrderByPartNumberAsc(sessionId: UUID): List<UploadPartJpaEntity>
    fun findBySessionIdAndPartNumber(sessionId: UUID, partNumber: Int): UploadPartJpaEntity?
}
interface DownloadSessionJpaRepository : JpaRepository<DownloadSessionJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): DownloadSessionJpaEntity?
    fun deleteByExpiresAtBefore(moment: Instant): Long
}
interface StorageQuotaJpaRepository : JpaRepository<StorageQuotaJpaEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from StorageQuotaJpaEntity q where q.ownerId = :ownerId")
    fun lockByOwnerId(@Param("ownerId") ownerId: UUID): StorageQuotaJpaEntity?
}
interface StorageReservationJpaRepository : JpaRepository<StorageReservationJpaEntity, UUID>

@Component
class JpaStorageTransactions(manager: PlatformTransactionManager) : StorageTransactions {
    private val template = TransactionTemplate(manager)
    override fun <T> run(block: () -> T): T = template.execute { block() }!!
}

@Component
class JpaStorageRepository(
    private val documents: StoredDocumentJpaRepository,
    private val versions: DocumentVersionJpaRepository,
    private val uploads: UploadSessionJpaRepository,
    private val parts: UploadPartJpaRepository,
    private val downloads: DownloadSessionJpaRepository,
    private val quotas: StorageQuotaJpaRepository,
    private val reservations: StorageReservationJpaRepository,
) : StorageRepository {

    override fun versionById(ownerId: UUID, versionId: UUID) =
        versions.findByIdAndOwnerId(versionId, ownerId)?.toDomain()

    override fun currentVersion(ownerId: UUID, documentId: UUID) =
        versions.findTopByOwnerIdAndDocumentIdOrderByVersionNumberDesc(ownerId, documentId)?.toDomain()

    override fun versions(ownerId: UUID, documentId: UUID) =
        versions.findAllByOwnerIdAndDocumentIdOrderByVersionNumberAsc(ownerId, documentId).map { it.toDomain() }

    @Transactional
    override fun saveVersion(version: DocumentVersion): DocumentVersion {
        val saved = versions.save(version.toEntity())
        val row = documents.findById(version.documentId).orElse(null)
            ?: StoredDocumentJpaEntity(documentId = version.documentId, ownerId = version.ownerId)
        row.storageState = version.state.name
        row.currentVersionId = version.id
        row.updatedAt = version.createdAt
        documents.save(row)
        return saved.toDomain()
    }

    override fun documentState(ownerId: UUID, documentId: UUID): DocumentState? =
        documents.findById(documentId).orElse(null)
            ?.takeIf { it.ownerId == ownerId }
            ?.let { runCatching { DocumentState.valueOf(it.storageState) }.getOrNull() }

    @Transactional
    override fun setDocumentState(ownerId: UUID, documentId: UUID, state: DocumentState, now: Instant) {
        val row = documents.findById(documentId).orElse(null)
            ?: StoredDocumentJpaEntity(documentId = documentId, ownerId = ownerId)
        row.storageState = state.name
        row.updatedAt = now
        documents.save(row)
    }

    override fun session(ownerId: UUID, sessionId: UUID) =
        uploads.findByIdAndOwnerId(sessionId, ownerId)?.toDomain()

    override fun findActiveSession(ownerId: UUID, documentId: UUID, expectedSize: Long, expectedSha256: String) =
        uploads.findFirstByOwnerIdAndDocumentIdAndExpectedSizeAndExpectedSha256AndState(
            ownerId, documentId, expectedSize, expectedSha256, UploadState.ACTIVE.name,
        )?.toDomain()

    override fun saveSession(session: UploadSession) = uploads.save(session.toEntity()).toDomain()

    override fun parts(sessionId: UUID) =
        parts.findAllBySessionIdOrderByPartNumberAsc(sessionId).map { it.toDomain() }

    @Transactional
    override fun savePart(sessionId: UUID, part: UploadPart): UploadPart {
        val row = parts.findBySessionIdAndPartNumber(sessionId, part.partNumber)
            ?: UploadPartJpaEntity(sessionId = sessionId, partNumber = part.partNumber)
        row.plainSize = part.plainSize
        row.storedSize = part.storedSize
        row.sha256 = part.sha256
        row.etag = part.etag
        row.createdAt = part.createdAt
        return parts.save(row).toDomain()
    }

    @Transactional
    override fun reserve(ownerId: UUID, sessionId: UUID, bytes: Long, maxBytes: Long, now: Instant) {
        val quota = lockOrCreateQuota(ownerId, maxBytes, now)
        val existing = reservations.findById(sessionId).orElse(null)
        if (existing != null) return
        if (quota.maxBytes - quota.usedBytes - quota.reservedBytes < bytes) {
            throw ConflictException("QUOTA_EXCEEDED", "The account storage quota is exhausted")
        }
        quota.reservedBytes += bytes
        quota.updatedAt = now
        quotas.save(quota)
        reservations.save(
            StorageReservationJpaEntity(sessionId, ownerId, bytes, "RESERVED", now, now),
        )
    }

    @Transactional
    override fun consume(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant) {
        val reservation = reservations.findById(sessionId).orElse(null) ?: return
        if (reservation.state != "RESERVED") return
        val quota = lockOrCreateQuota(ownerId, bytes, now)
        quota.reservedBytes = (quota.reservedBytes - reservation.bytes).coerceAtLeast(0)
        quota.usedBytes += reservation.bytes
        quota.updatedAt = now
        quotas.save(quota)
        reservation.state = "CONSUMED"
        reservation.updatedAt = now
        reservations.save(reservation)
    }

    @Transactional
    override fun release(ownerId: UUID, sessionId: UUID, bytes: Long, now: Instant) {
        val reservation = reservations.findById(sessionId).orElse(null) ?: return
        if (reservation.state != "RESERVED") return
        val quota = lockOrCreateQuota(ownerId, bytes, now)
        quota.reservedBytes = (quota.reservedBytes - reservation.bytes).coerceAtLeast(0)
        quota.updatedAt = now
        quotas.save(quota)
        reservation.state = "RELEASED"
        reservation.updatedAt = now
        reservations.save(reservation)
    }

    @Transactional
    override fun quota(ownerId: UUID, maxBytes: Long): StorageQuota =
        lockOrCreateQuota(ownerId, maxBytes, Instant.now()).toDomain()

    override fun saveDownloadSession(session: DownloadSession) {
        downloads.save(session.toEntity())
    }

    override fun downloadSession(ownerId: UUID, sessionId: UUID) =
        downloads.findByIdAndOwnerId(sessionId, ownerId)?.toDomain()

    @Transactional
    override fun deleteDownloadSessionsBefore(now: Instant): Int =
        downloads.deleteByExpiresAtBefore(now).toInt()

    override fun sessionsInState(state: UploadState) = uploads.findAllByState(state.name).map { it.toDomain() }

    private fun lockOrCreateQuota(ownerId: UUID, maxBytes: Long, now: Instant): StorageQuotaJpaEntity =
        quotas.lockByOwnerId(ownerId)
            ?: quotas.save(StorageQuotaJpaEntity(ownerId, maxBytes.coerceAtLeast(1), 0, 0, now))
}

private fun DocumentVersionJpaEntity.toDomain() = DocumentVersion(
    id, documentId, ownerId, versionNumber, objectKey, storageProvider, originalFilename,
    mimeType, fileSize, sha256, encryptionAlgorithm, DocumentState.valueOf(state), deviceId,
    createdAt, deletedAt,
)

private fun DocumentVersion.toEntity() = DocumentVersionJpaEntity(
    id, documentId, ownerId, versionNumber, objectKey, storageProvider, originalFilename,
    mimeType, fileSize, sha256, encryptionAlgorithm, state.name, deviceId, createdAt, deletedAt,
)

private fun UploadSessionJpaEntity.toDomain() = UploadSession(
    id, documentId, ownerId, deviceId, expectedSize, expectedSha256, mimeType, originalFilename,
    partSize, expectedParts, UploadState.valueOf(state), objectKey, providerUploadId,
    storageProvider, encryptionAlgorithm, createdAt, updatedAt, expiresAt, completedVersionId,
)

private fun UploadSession.toEntity() = UploadSessionJpaEntity(
    id, documentId, ownerId, deviceId, expectedSize, expectedSha256, mimeType, originalFilename,
    partSize, expectedParts, state.name, objectKey, providerUploadId, storageProvider,
    encryptionAlgorithm, createdAt, updatedAt, expiresAt, completedVersionId,
)

private fun UploadPartJpaEntity.toDomain() = UploadPart(partNumber, plainSize, storedSize, sha256, etag, createdAt)

private fun DownloadSession.toEntity() = DownloadSessionJpaEntity(
    id, documentId, ownerId, versionId, deviceId, createdAt, expiresAt,
)

private fun DownloadSessionJpaEntity.toDomain() = DownloadSession(
    id, documentId, ownerId, versionId, deviceId, createdAt, expiresAt,
)

private fun StorageQuotaJpaEntity.toDomain() = StorageQuota(ownerId, maxBytes, usedBytes, reservedBytes)
