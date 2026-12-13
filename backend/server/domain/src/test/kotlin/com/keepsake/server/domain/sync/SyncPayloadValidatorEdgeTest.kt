package com.keepsake.server.domain.sync

import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncPayloadValidatorEdgeTest {
    @Test
    fun `document rejects negative fileSize and an overlong title`() {
        val negative = mapOf(
            "title" to "Doc", "originalFilename" to "d.pdf", "mimeType" to "application/pdf",
            "documentType" to "PDF", "fileSize" to "-1",
        )
        assertEquals("fileSize must be zero or more", SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, negative))
        val overlong = mapOf(
            "title" to "x".repeat(301), "originalFilename" to "d.pdf", "mimeType" to "application/pdf",
            "documentType" to "PDF",
        )
        assertEquals("title is too long", SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, overlong))
    }

    @Test
    fun `entity rejects an out of range confidence and a blank name`() {
        val confidence = mapOf("kind" to "ORG", "canonicalName" to "Acme", "confidence" to "1.5")
        assertEquals("confidence must be between 0 and 1", SyncPayloadValidator.validate(SyncResourceType.ENTITY, confidence))
        val blank = mapOf("kind" to "PERSON", "canonicalName" to "  ")
        assertEquals("canonicalName is required", SyncPayloadValidator.validate(SyncResourceType.ENTITY, blank))
    }

    @Test
    fun `event rejects an overlong description and a missing allDay flag`() {
        val long = mapOf(
            "title" to "Rent", "category" to "PAYMENT_DUE", "allDay" to "true",
            "eventDate" to "2026-04-01", "description" to "x".repeat(2001),
        )
        assertEquals("description is too long", SyncPayloadValidator.validate(SyncResourceType.EVENT, long))
        val missing = mapOf("title" to "Rent", "category" to "PAYMENT_DUE")
        assertEquals("allDay is required", SyncPayloadValidator.validate(SyncResourceType.EVENT, missing))
    }

    @Test
    fun `timed event rejects an invalid end instant and a bad zone`() {
        val badEnd = mapOf(
            "title" to "Call", "category" to "APPOINTMENT", "allDay" to "false",
            "startAt" to "2026-04-01T10:00:00Z", "endAt" to "not-a-date",
        )
        assertEquals("endAt is not a valid instant", SyncPayloadValidator.validate(SyncResourceType.EVENT, badEnd))
        val badZone = mapOf(
            "title" to "Call", "category" to "APPOINTMENT", "allDay" to "false",
            "startAt" to "2026-04-01T10:00:00Z", "timezone" to "Not/AZone",
        )
        assertEquals("timezone is not a valid zone", SyncPayloadValidator.validate(SyncResourceType.EVENT, badZone))
    }

    @Test
    fun `relationship rejects a missing source endpoint`() {
        val payload = mapOf(
            "sourceType" to "DOCUMENT", "targetType" to "ENTITY", "relationshipType" to "REFERENCES",
            "targetId" to UUID.randomUUID().toString(),
        )
        assertEquals("sourceId is required", SyncPayloadValidator.validate(SyncResourceType.RELATIONSHIP, payload))
    }

    @Test
    fun `relationship rejects a self endpoint when types and ids match`() {
        val id = UUID.randomUUID().toString()
        val payload = mapOf(
            "sourceType" to "DOCUMENT", "sourceId" to id, "targetType" to "DOCUMENT", "targetId" to id,
            "relationshipType" to "REFERENCES",
        )
        assertEquals("a relationship cannot point at itself", SyncPayloadValidator.validate(SyncResourceType.RELATIONSHIP, payload))
    }

    @Test
    fun `relationship rejects a confidence above one`() {
        val payload = mapOf(
            "sourceType" to "DOCUMENT", "sourceId" to UUID.randomUUID().toString(),
            "targetType" to "ENTITY", "targetId" to UUID.randomUUID().toString(),
            "relationshipType" to "REFERENCES", "confidence" to "2",
        )
        assertEquals("confidence must be between 0 and 1", SyncPayloadValidator.validate(SyncResourceType.RELATIONSHIP, payload))
    }

    @Test
    fun `an empty document payload reports the missing title`() {
        assertEquals("title is required", SyncPayloadValidator.validate(SyncResourceType.DOCUMENT, emptyMap()))
    }
}
