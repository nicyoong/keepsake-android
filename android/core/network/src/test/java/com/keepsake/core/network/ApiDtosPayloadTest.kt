package com.keepsake.core.network

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ApiDtosPayloadTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `document and entity requests round trip`() {
        val document = CreateDocumentRequestDto(
            title = "Lease",
            originalFilename = "lease.pdf",
            mimeType = "application/pdf",
            documentType = "PDF",
        )
        assertTrue(json.encodeToString(CreateDocumentRequestDto.serializer(), document).contains("lease.pdf"))
        val update = UpdateDocumentRequestDto(title = "Lease 2026", tags = listOf("home"))
        assertTrue(json.encodeToString(UpdateDocumentRequestDto.serializer(), update).contains("home"))
        val entity = CreateEntityRequestDto(kind = "ORG", canonicalName = "Acme")
        assertTrue(json.encodeToString(CreateEntityRequestDto.serializer(), entity).contains("Acme"))
    }

    @Test
    fun `page and device payloads round trip`() {
        val decoded = json.decodeFromString<PageDto<String>>(
            """{"items":["a","b"],"page":0,"size":20,"total":2,"hasNext":false}""",
        )
        assertEquals(2, decoded.items.size)
        val device = DeviceDto(
            id = "dev1",
            name = "Pixel",
            platform = "android",
            appVersion = "1.0",
            registeredAt = "2026-01-01T10:00:00Z",
            active = true,
        )
        assertTrue(json.encodeToString(DeviceDto.serializer(), device).contains("Pixel"))
    }

    @Test
    fun `error payloads decode field errors`() {
        val error = ApiErrorDto(
            code = "VALIDATION_FAILED",
            message = "Invalid",
            status = 400,
            fieldErrors = listOf(FieldErrorDto("email", "Required")),
            correlationId = "c1",
        )
        val decoded = json.decodeFromString<ApiErrorDto>(json.encodeToString(ApiErrorDto.serializer(), error))
        assertEquals("email", decoded.fieldErrors.single().field)
        assertEquals("c1", decoded.correlationId)
    }
}
