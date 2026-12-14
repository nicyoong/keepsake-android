package com.keepsake.core.network

import kotlinx.serialization.Serializable

@Serializable
data class CreateUploadRequestDto(
    val expectedSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
    val deviceId: String? = null,
)

@Serializable
data class UploadPartResponseDto(
    val partNumber: Int,
    val size: Long,
    val sha256: String,
    val etag: String,
    val alreadyStored: Boolean,
)

@Serializable
data class UploadSessionDto(
    val uploadId: String,
    val documentId: String,
    val state: String,
    val expectedSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
    val partSize: Long,
    val expectedParts: Int,
    val uploadedBytes: Long,
    val nextPartNumber: Int,
    val uploadedParts: List<UploadPartResponseDto> = emptyList(),
    val expiresAt: String,
    val completedVersionId: String? = null,
)

@Serializable
data class DocumentVersionDto(
    val versionId: String,
    val documentId: String,
    val versionNumber: Int,
    val state: String,
    val fileSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
    val encryptionAlgorithm: String,
)

@Serializable
data class CreateDownloadRequestDto(
    val versionId: String? = null,
    val deviceId: String? = null,
)

@Serializable
data class DownloadTicketDto(
    val downloadId: String,
    val documentId: String,
    val versionId: String,
    val expiresAt: String,
    val fileSize: Long,
    val sha256: String,
    val mimeType: String,
    val originalFilename: String,
)

@Serializable
data class StorageUsageDto(
    val maxBytes: Long,
    val usedBytes: Long,
    val reservedBytes: Long,
    val availableBytes: Long,
)
