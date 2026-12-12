package com.keepsake.core.network

import com.keepsake.core.model.DocType
import com.keepsake.core.model.EntityKind
import com.keepsake.core.model.IngestState
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RemoteMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun authResponseDecodesTheContract() {
        val decoded = json.decodeFromString<AuthResponseDto>(
            """{"tokenType":"Bearer","accessToken":"a","refreshToken":"r",
               "accessTokenExpiresAt":"2026-01-01T10:15:00Z",
               "refreshTokenExpiresAt":"2026-01-31T10:00:00Z",
               "user":{"id":"u1","email":"ada@example.com","displayName":"Ada","status":"ACTIVE",
               "createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z"}}"""
        )
        assertEquals("a", decoded.accessToken)
        assertEquals("ACTIVE", decoded.user.status)
    }

    @Test
    fun documentMetadataMapsTheFieldsTheServerOwns() {
        val dto = DocumentDto(
            id = "d1",
            clientId = "local-1",
            title = "Lease",
            originalFilename = "lease.pdf",
            mimeType = "application/pdf",
            fileSize = 2048,
            documentType = "PDF",
            processingStatus = "READY",
            tags = listOf("home"),
            createdAt = "2026-01-01T10:00:00Z",
            updatedAt = "2026-01-02T10:00:00Z",
            version = 3,
        )
        val document = dto.toDomain()
        assertEquals("Lease", document.title)
        assertEquals(DocType.PDF, document.type)
        assertEquals(IngestState.READY, document.state)
        assertEquals(Instant.parse("2026-01-01T10:00:00Z").toEpochMilli(), document.createdAt)
        assertEquals("", document.contentHash)
    }

    @Test
    fun entityKindMapsByNameAndFallsBackToGeneric() {
        val dto = EntityDto(
            id = "e1",
            kind = "ORG",
            canonicalName = "Acme",
            aliases = listOf("ACME"),
            confidence = 0.9f,
            createdAt = "2026-01-01T10:00:00Z",
            updatedAt = "2026-01-01T10:00:00Z",
            version = 1,
        )
        assertEquals(EntityKind.ORG, dto.toDomain().kind)
        assertEquals(EntityKind.GENERIC, dto.copy(kind = "UNKNOWN").toDomain().kind)
    }
}
