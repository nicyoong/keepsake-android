package com.keepsake.server.domain.storage

import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Lifecycle of a document binary. The server stores only the states it can observe:
 * UPLOAD_PENDING, UPLOADING, VERIFYING, AVAILABLE, FAILED, CANCELLED and
 * DELETION_PENDING. The download states exist so an Android client can map its local
 * transfer state with the same names. [canTransitionTo] rejects every other move.
 */
enum class DocumentState {
    LOCAL_ONLY,
    UPLOAD_PENDING,
    UPLOADING,
    VERIFYING,
    AVAILABLE,
    DOWNLOAD_PENDING,
    DOWNLOADING,
    VERIFIED,
    FAILED,
    CANCELLED,
    DELETION_PENDING;

    fun canTransitionTo(next: DocumentState): Boolean = next in allowed[this].orEmpty()

    companion object {
        private val allowed: Map<DocumentState, Set<DocumentState>> = mapOf(
            LOCAL_ONLY to setOf(UPLOAD_PENDING, CANCELLED),
            UPLOAD_PENDING to setOf(UPLOADING, FAILED, CANCELLED),
            UPLOADING to setOf(VERIFYING, FAILED, CANCELLED),
            VERIFYING to setOf(AVAILABLE, FAILED),
            AVAILABLE to setOf(DOWNLOAD_PENDING, DELETION_PENDING),
            DOWNLOAD_PENDING to setOf(DOWNLOADING, AVAILABLE, FAILED),
            DOWNLOADING to setOf(VERIFIED, AVAILABLE, FAILED),
            VERIFIED to setOf(AVAILABLE, DELETION_PENDING),
            FAILED to setOf(UPLOAD_PENDING, CANCELLED, DELETION_PENDING),
            CANCELLED to setOf(UPLOAD_PENDING, DELETION_PENDING),
            DELETION_PENDING to emptySet(),
        )

        fun requireTransition(from: DocumentState, to: DocumentState) {
            if (!from.canTransitionTo(to)) {
                throw InvalidStateTransitionException(from, to)
            }
        }
    }
}

class InvalidStateTransitionException(val from: DocumentState, val to: DocumentState) :
    IllegalStateException("Cannot move a document from $from to $to")

/** Server side state of one multipart upload session. */
enum class UploadState { ACTIVE, VERIFYING, COMPLETED, CANCELLED, EXPIRED, FAILED }

/** One immutable binary version of a document. A new upload never rewrites a row. */
data class DocumentVersion(
    val id: UUID,
    val documentId: UUID,
    val ownerId: UUID,
    val versionNumber: Int,
    val objectKey: String,
    val storageProvider: String,
    val originalFilename: String,
    val mimeType: String,
    val fileSize: Long,
    val sha256: String,
    val encryptionAlgorithm: String,
    val state: DocumentState,
    val deviceId: String?,
    val createdAt: Instant,
    val deletedAt: Instant? = null,
) {
    val isAvailable: Boolean get() = state == DocumentState.AVAILABLE && deletedAt == null
}

data class UploadPart(
    val partNumber: Int,
    val plainSize: Long,
    val storedSize: Long,
    val sha256: String,
    val etag: String,
    val createdAt: Instant,
)

data class UploadSession(
    val id: UUID,
    val documentId: UUID,
    val ownerId: UUID,
    val deviceId: String?,
    val expectedSize: Long,
    val expectedSha256: String,
    val mimeType: String,
    val originalFilename: String,
    val partSize: Long,
    val expectedParts: Int,
    val state: UploadState,
    val objectKey: String,
    val providerUploadId: String,
    val storageProvider: String,
    val encryptionAlgorithm: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val expiresAt: Instant,
    val completedVersionId: UUID? = null,
)

data class DownloadSession(
    val id: UUID,
    val documentId: UUID,
    val ownerId: UUID,
    val versionId: UUID,
    val deviceId: String?,
    val createdAt: Instant,
    val expiresAt: Instant,
)

data class StorageQuota(
    val ownerId: UUID,
    val maxBytes: Long,
    val usedBytes: Long,
    val reservedBytes: Long,
) {
    val availableBytes: Long get() = (maxBytes - usedBytes - reservedBytes).coerceAtLeast(0)
}

data class StorageUsage(
    val maxBytes: Long,
    val usedBytes: Long,
    val reservedBytes: Long,
    val availableBytes: Long,
)

data class StorageObjectMetadata(
    val key: String,
    val size: Long,
    val contentType: String,
    val etag: String? = null,
)

data class StoragePart(val partNumber: Int, val etag: String)

/** Configuration the upload and download services enforce. */
data class StoragePolicy(
    val partSize: Long = 5L * 1024 * 1024,
    val maxFileSize: Long = 200L * 1024 * 1024,
    val maxParts: Int = 10_000,
    val maxConcurrentParts: Int = 4,
    val uploadSessionTtl: Duration = Duration.ofHours(24),
    val downloadSessionTtl: Duration = Duration.ofMinutes(5),
    val maxQuotaBytes: Long = 2L * 1024 * 1024 * 1024,
) {
    fun partsFor(size: Long): Int = ((size + partSize - 1) / partSize).toInt()
}
