package com.keepsake.core.network

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TransferDtosTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun <T> roundTrip(serializer: kotlinx.serialization.KSerializer<T>, value: T): T =
        json.decodeFromString(serializer, json.encodeToString(serializer, value))

    @Test
    fun `an upload session keeps its optional fields`() {
        val session = UploadSessionDto(
            uploadId = "u1", documentId = "d1", state = "ACTIVE", expectedSize = 10,
            sha256 = "a".repeat(64), mimeType = "application/pdf", originalFilename = "lease.pdf",
            partSize = 5, expectedParts = 2, uploadedBytes = 5, nextPartNumber = 2,
            expiresAt = "2026-01-01T11:00:00Z",
        )
        assertTrue(session.uploadedParts.isEmpty())
        assertNull(session.completedVersionId)
        val decoded = roundTrip(UploadSessionDto.serializer(), session.copy(completedVersionId = "v1"))
        assertEquals("v1", decoded.completedVersionId)
        assertEquals("lease.pdf", decoded.originalFilename)
    }

    @Test
    fun `upload requests and part responses round trip`() {
        val request = CreateUploadRequestDto(10, "b".repeat(64), "application/pdf", "lease.pdf")
        val decoded = roundTrip(CreateUploadRequestDto.serializer(), request)
        assertEquals(10L, decoded.expectedSize)
        assertNull(decoded.deviceId)
        val part = UploadPartResponseDto(1, 5, "b".repeat(64), "etag-1", true)
        val partDecoded = roundTrip(UploadPartResponseDto.serializer(), part)
        assertEquals("etag-1", partDecoded.etag)
        assertTrue(partDecoded.alreadyStored)
    }

    @Test
    fun `a version and a download request round trip`() {
        val version = DocumentVersionDto(
            "v1", "d1", 1, "AVAILABLE", 10, "c".repeat(64),
            "application/pdf", "lease.pdf", "AES-256-GCM",
        )
        val decoded = roundTrip(DocumentVersionDto.serializer(), version)
        assertEquals(1, decoded.versionNumber)
        assertEquals("AES-256-GCM", decoded.encryptionAlgorithm)
        val request = CreateDownloadRequestDto("v1")
        assertEquals("v1", roundTrip(CreateDownloadRequestDto.serializer(), request).versionId)
    }

    @Test
    fun `a download ticket and storage usage round trip`() {
        val ticket = DownloadTicketDto(
            "dl1", "d1", "v1", "2026-01-01T11:00:00Z", 10, "d".repeat(64),
            "application/pdf", "lease.pdf",
        )
        assertEquals("dl1", roundTrip(DownloadTicketDto.serializer(), ticket).downloadId)
        val usage = StorageUsageDto(100, 10, 5, 85)
        assertEquals(85L, roundTrip(StorageUsageDto.serializer(), usage).availableBytes)
    }
}
