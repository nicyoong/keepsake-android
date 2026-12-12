package com.keepsake.feature.sync

import com.keepsake.core.network.CreateDownloadRequestDto
import com.keepsake.core.network.CreateUploadRequestDto
import com.keepsake.core.network.DocumentVersionDto
import com.keepsake.core.network.DownloadTicketDto
import com.keepsake.core.network.KeepsakeApi
import com.keepsake.core.network.StorageUsageDto
import com.keepsake.core.network.UploadPartResponseDto
import com.keepsake.core.network.UploadSessionDto
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/** The remote surface the transfer engine needs, so tests run without HTTP. */
interface TransferRemote {
    suspend fun createUpload(
        documentId: String,
        size: Long,
        sha256: String,
        mimeType: String,
        filename: String,
    ): UploadSessionDto

    suspend fun uploadPart(
        uploadId: String,
        partNumber: Int,
        sha256: String,
        bytes: ByteArray,
    ): UploadPartResponseDto

    suspend fun completeUpload(uploadId: String): DocumentVersionDto

    suspend fun createDownload(documentId: String): DownloadTicketDto

    suspend fun downloadRange(downloadId: String, offset: Long): InputStream

    suspend fun usage(): StorageUsageDto
}

@Singleton
class NetworkTransferRemote @Inject constructor(private val api: KeepsakeApi) : TransferRemote {

    override suspend fun createUpload(
        documentId: String,
        size: Long,
        sha256: String,
        mimeType: String,
        filename: String,
    ): UploadSessionDto = api.createUpload(
        documentId,
        CreateUploadRequestDto(size, sha256, mimeType, filename),
    )

    override suspend fun uploadPart(
        uploadId: String,
        partNumber: Int,
        sha256: String,
        bytes: ByteArray,
    ): UploadPartResponseDto = api.uploadPart(
