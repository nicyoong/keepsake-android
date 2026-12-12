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

    @Test
    fun `a dated event keeps a civil date and no instant`() {
        val event = mapOf("title" to "Rent", "category" to "PAYMENT_DUE", "allDay" to "true", "eventDate" to "2026-04-01")
        assertNull(SyncPayloadValidator.validate(SyncResourceType.EVENT, event))
        assertEquals(
            "an all day event must not have an instant",
            SyncPayloadValidator.validate(SyncResourceType.EVENT, event + ("startAt" to "2026-04-01T00:00:00Z")),
        )
    }

    @Test
    fun `a timed event needs an ordered range`() {
        val event = mapOf(
            "title" to "Call",
            "category" to "APPOINTMENT",
            "allDay" to "false",
            "startAt" to "2026-04-01T10:00:00Z",
            "endAt" to "2026-04-01T11:00:00Z",
        )
        assertNull(SyncPayloadValidator.validate(SyncResourceType.EVENT, event))
        assertEquals(
            "endAt must be after startAt",
            SyncPayloadValidator.validate(SyncResourceType.EVENT, event + ("endAt" to "2026-04-01T09:00:00Z")),
        )
    }

    @Test
    fun `a relationship needs two valid endpoints and a type`() {
        val relationship = mapOf(
            "sourceType" to "DOCUMENT",
            "sourceId" to java.util.UUID.randomUUID().toString(),
            "targetType" to "ENTITY",
            "targetId" to java.util.UUID.randomUUID().toString(),
            "relationshipType" to "REFERENCES",
        )
        assertNull(SyncPayloadValidator.validate(SyncResourceType.RELATIONSHIP, relationship))
        assertEquals(
            "a relationship cannot point at itself",
            SyncPayloadValidator.validate(
                SyncResourceType.RELATIONSHIP,
                relationship + ("targetType" to "DOCUMENT") + ("targetId" to relationship["sourceId"]!!),
            ),
        )
    }
}
