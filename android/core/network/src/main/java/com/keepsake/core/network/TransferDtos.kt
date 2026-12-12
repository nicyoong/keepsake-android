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
