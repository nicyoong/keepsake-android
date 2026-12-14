package com.keepsake.feature.sync

import com.keepsake.core.network.CreateDownloadRequestDto
import com.keepsake.core.network.CreateUploadRequestDto
import com.keepsake.core.network.DocumentVersionDto
import com.keepsake.core.network.DownloadTicketDto
import com.keepsake.core.network.KeepsakeApi
import com.keepsake.core.network.StorageUsageDto
import com.keepsake.core.network.UploadPartResponseDto
import com.keepsake.core.network.UploadSessionDto
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferRemoteTest {
    private val api = mockk<KeepsakeApi>()
    private val remote = NetworkTransferRemote(api)
    private val session = UploadSessionDto(
        "u1", "d1", "ACTIVE", 10, "a".repeat(64), "application/pdf", "lease.pdf",
        5, 2, 0, 1, emptyList(), "2026-01-01T11:00:00Z",
    )

    @Test
    fun `an upload is created with the document metadata`() = runTest {
        val body = slot<CreateUploadRequestDto>()
        coEvery { api.createUpload("d1", capture(body)) } returns session
        val result = remote.createUpload("d1", 10, "a".repeat(64), "application/pdf", "lease.pdf")
        assertEquals("u1", result.uploadId)
        assertEquals("lease.pdf", body.captured.originalFilename)
        assertEquals(10L, body.captured.expectedSize)
    }

    @Test
    fun `a part is sent as an octet stream with its checksum`() = runTest {
        val body = slot<RequestBody>()
        coEvery { api.uploadPart("u1", 2, "sha", capture(body)) } returns
            UploadPartResponseDto(2, 3, "sha", "etag-2", false)
        val part = remote.uploadPart("u1", 2, "sha", byteArrayOf(1, 2, 3))
        assertEquals("etag-2", part.etag)
        assertEquals("application/octet-stream", body.captured.contentType().toString())
        assertEquals(3L, body.captured.contentLength())
    }

    @Test
    fun `completion and usage pass through`() = runTest {
        coEvery { api.completeUpload("u1") } returns DocumentVersionDto(
            "v1", "d1", 1, "AVAILABLE", 10, "a".repeat(64),
            "application/pdf", "lease.pdf", "AES-256-GCM",
        )
        coEvery { api.storageUsage() } returns StorageUsageDto(100, 10, 0, 90)
        assertEquals("v1", remote.completeUpload("u1").versionId)
        assertEquals(90L, remote.usage().availableBytes)
    }

    @Test
    fun `a download starts without a range and then asks from an offset`() = runTest {
        coEvery { api.createDownload("d1", any()) } returns DownloadTicketDto(
            "dl1", "d1", "v1", "2026-01-01T11:00:00Z", 10, "a".repeat(64),
            "application/pdf", "lease.pdf",
        )
        assertEquals("dl1", remote.createDownload("d1").downloadId)
        coEvery { api.downloadRange("dl1", null) } returns "abc".toResponseBody()
        coEvery { api.downloadRange("dl1", "bytes=4-") } returns "def".toResponseBody()
        assertTrue(remote.downloadRange("dl1", 0).use { it.readBytes() }.contentEquals("abc".toByteArray()))
        assertTrue(remote.downloadRange("dl1", 4).use { it.readBytes() }.contentEquals("def".toByteArray()))
    }

    @Test
    fun `a download sends an empty version request`() = runTest {
        val request = slot<CreateDownloadRequestDto>()
        coEvery { api.createDownload("d1", capture(request)) } returns DownloadTicketDto(
            "dl1", "d1", "v1", "2026-01-01T11:00:00Z", 0, "", "application/pdf", "x",
        )
        remote.createDownload("d1")
        assertEquals(null, request.captured.versionId)
    }
}
