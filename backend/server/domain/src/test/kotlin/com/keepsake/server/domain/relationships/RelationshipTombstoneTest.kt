package com.keepsake.server.domain.relationships

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RelationshipTombstoneTest {

    @Test
    fun `a deletion time marks the edge as deleted`() {
        val record = RelationshipRecord(
            UUID.randomUUID(), UUID.randomUUID(),
            NodeType.DOCUMENT, UUID.randomUUID(),
            NodeType.ENTITY, UUID.randomUUID(),
            RelationshipType.REFERENCES, 1f, null,
            Instant.EPOCH, Instant.EPOCH,
        )
        assertFalse(record.isDeleted)
        assertTrue(record.copy(deletedAt = Instant.EPOCH.plusSeconds(1)).isDeleted)
    }
}
