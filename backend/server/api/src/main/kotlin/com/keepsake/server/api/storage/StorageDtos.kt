package com.keepsake.server.api.storage

import com.keepsake.server.domain.storage.DocumentVersion
import com.keepsake.server.domain.storage.StorageUsage
import com.keepsake.server.domain.storage.UploadPart
import com.keepsake.server.domain.storage.UploadSession
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class CreateUploadRequest(
    @field:Positive val expectedSize: Long,
    @field:Pattern(regexp = "[0-9a-fA-F]{64}") val sha256: String,
    @field:NotBlank @field:Size(max = 150) val mimeType: String,
    @field:NotBlank @field:Size(max = 255) val originalFilename: String,
    @field:Size(max = 120) val deviceId: String? = null,
)

data class UploadPartResponse(
    val partNumber: Int,
    val size: Long,
    val sha256: String,
    val etag: String,
    val alreadyStored: Boolean,
)

data class UploadSessionResponse(
    val uploadId: UUID,
    val documentId: UUID,
    val state: String,
    val expectedSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
    val partSize: Long,
    val expectedParts: Int,
    val uploadedBytes: Long,
    val nextPartNumber: Int,
    val uploadedParts: List<UploadPartResponse>,
    val createdAt: Instant,
    val updatedAt: Instant,
    val expiresAt: Instant,
    val completedVersionId: UUID?,
) {
    companion object {
        fun from(session: UploadSession, parts: List<UploadPart>, next: Int, uploaded: Long) =
            UploadSessionResponse(
                session.id, session.documentId, session.state.name, session.expectedSize,
                session.expectedSha256, session.mimeType, session.originalFilename, session.partSize,
                session.expectedParts, uploaded, next,
                parts.map { UploadPartResponse(it.partNumber, it.plainSize, it.sha256, it.etag, false) },
                session.createdAt, session.updatedAt, session.expiresAt, session.completedVersionId,
            )
    }
}

data class DocumentVersionResponse(
    val versionId: UUID,
    val documentId: UUID,
    val versionNumber: Int,
    val state: String,
    val fileSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
    val encryptionAlgorithm: String,
    val createdAt: Instant,
) {
    companion object {
        fun from(version: DocumentVersion) = DocumentVersionResponse(
            version.id, version.documentId, version.versionNumber, version.state.name,
            version.fileSize, version.sha256, version.mimeType, version.originalFilename,
            version.encryptionAlgorithm, version.createdAt,
        )
    }
}

data class CreateDownloadRequest(
    val versionId: UUID? = null,
    @field:Size(max = 120) val deviceId: String? = null,
)

data class DownloadTicketResponse(
    val downloadId: UUID,
    val documentId: UUID,
    val versionId: UUID,
    val expiresAt: Instant,
    val fileSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
)

data class StorageUsageResponse(
    val maxBytes: Long,
    val usedBytes: Long,
    val reservedBytes: Long,
    val availableBytes: Long,
) {
    companion object {
        fun from(usage: StorageUsage) =
            StorageUsageResponse(usage.maxBytes, usage.usedBytes, usage.reservedBytes, usage.availableBytes)
    }
}
