package com.keepsake.core.network

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ApiDtosSerializationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `event request and response round trip`() {
        val request = CreateEventRequestDto(
            title = "Rent",
            category = "PAYMENT_DUE",
            allDay = true,
            eventDate = "2026-04-01",
        )
        val encoded = json.encodeToString(CreateEventRequestDto.serializer(), request)
        assertTrue(encoded.contains("PAYMENT_DUE"))
        val event = EventDto(
            id = "e1",
            title = "Rent",
            category = "PAYMENT_DUE",
            allDay = true,
            eventDate = "2026-04-01",
            createdAt = "2026-01-01T10:00:00Z",
            updatedAt = "2026-01-01T10:00:00Z",
            version = 1,
        )
        val decoded = json.decodeFromString<EventDto>(json.encodeToString(EventDto.serializer(), event))
        assertEquals("Rent", decoded.title)
        assertTrue(decoded.allDay)
    }

    @Test
    fun `relationship request and response round trip`() {
        val request = CreateRelationshipRequestDto(
            sourceType = "DOCUMENT",
            sourceId = "d1",
            targetType = "ENTITY",
            targetId = "e1",
            relationshipType = "REFERENCES",
        )
        assertTrue(json.encodeToString(CreateRelationshipRequestDto.serializer(), request).contains("REFERENCES"))
        val relationship = RelationshipDto(
            id = "r1",
            sourceType = "DOCUMENT",
            sourceId = "d1",
            targetType = "ENTITY",
            targetId = "e1",
            relationshipType = "REFERENCES",
            confidence = 1f,
            createdAt = "2026-01-01T10:00:00Z",
            updatedAt = "2026-01-01T10:00:00Z",
            version = 1,
        )
        val decoded = json.decodeFromString<RelationshipDto>(
            json.encodeToString(RelationshipDto.serializer(), relationship),
        )
        assertEquals("e1", decoded.targetId)
    }
}
