package com.keepsake.server.persistence.sync

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RelationshipSyncMapperTest {

    @Test
    fun `an edge keeps both endpoints and its direction`() {
        val source = UUID.randomUUID()
        val target = UUID.randomUUID()
        val row = RelationshipSyncMapper.newRow(
            UUID.randomUUID(), UUID.randomUUID(), Instant.EPOCH,
            mapOf(
                "sourceType" to "DOCUMENT", "sourceId" to source.toString(),
                "targetType" to "ENTITY", "targetId" to target.toString(),
                "relationshipType" to "REFERENCES", "confidence" to "0.7",
            ),
        )
        val payload = RelationshipSyncMapper.payload(row)
        assertEquals(source, UUID.fromString(payload["sourceId"]))
        assertEquals("ENTITY", payload["targetType"])
        assertEquals("REFERENCES", payload["relationshipType"])
    }
}
