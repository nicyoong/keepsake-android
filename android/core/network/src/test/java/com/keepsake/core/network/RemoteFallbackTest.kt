package com.keepsake.core.network

import com.keepsake.core.model.DocType
import com.keepsake.core.model.EntityKind
import com.keepsake.core.model.IngestState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RemoteFallbackTest {

    private val document = DocumentDto(
        id = "d1",
        title = "Lease",
        originalFilename = "lease.pdf",
        mimeType = "application/pdf",
        documentType = "UNKNOWN",
        processingStatus = "UNKNOWN",
        createdAt = "not-a-date",
        updatedAt = "2026-01-02T10:00:00Z",
        version = 2,
    )

    @Test
    fun `unknown document type falls back to pdf`() {
        assertEquals(DocType.PDF, document.toDomain().type)
    }

    @Test
    fun `unknown processing status falls back to queued`() {
        assertEquals(IngestState.QUEUED, document.toDomain().state)
    }

    @Test
    fun `an invalid instant becomes zero`() {
        assertEquals(0L, document.toDomain().createdAt)
    }

    @Test
    fun `a missing file size becomes zero`() {
        assertEquals(0L, document.toDomain().fileSize)
    }

    @Test
    fun `an unknown entity kind falls back to generic`() {
        val dto = EntityDto(
            id = "e1",
            kind = "UNKNOWN",
            canonicalName = "Acme",
            confidence = 0.5f,
            createdAt = "2026-01-01T10:00:00Z",
            updatedAt = "2026-01-01T10:00:00Z",
            version = 1,
        )
        assertEquals(EntityKind.GENERIC, dto.toDomain().kind)
    }

    @Test
    fun `parseInstant accepts iso text and rejects text`() {
        assertEquals(0L, parseInstant("nope"))
        assertEquals(1767265200000L, parseInstant("2026-01-01T11:00:00Z"))
    }
}
