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

    @Test
    fun `an entity needs a known kind and a name`() {
        val entity = mapOf("kind" to "ORG", "canonicalName" to "Acme", "confidence" to "0.9")
        assertNull(SyncPayloadValidator.validate(SyncResourceType.ENTITY, entity))
        assertEquals(
            "kind is not valid",
            SyncPayloadValidator.validate(SyncResourceType.ENTITY, entity + ("kind" to "ALIEN")),
        )
    }
}
