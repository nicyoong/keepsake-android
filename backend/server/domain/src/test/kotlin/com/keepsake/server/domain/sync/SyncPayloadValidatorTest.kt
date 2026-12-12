package com.keepsake.server.domain.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SyncPayloadValidatorTest {
    private val document = mapOf(
        "title" to "Lease",
        "originalFilename" to "lease.pdf",
        "mimeType" to "application/pdf",
        "documentType" to "PDF",
        "fileSize" to "1024",
    )

    @Test
    fun `a complete document payload is accepted`() {
        assertNull(SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, document))
    }

    @Test
    fun `a missing title is rejected`() {
        val payload = document + ("title" to " ")
        assertEquals("title is required", SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, payload))
    }

    @Test
    fun `an unknown document type is rejected`() {
        val payload = document + ("documentType" to "EXE")
        assertEquals("documentType is not valid", SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, payload))
    }
}
