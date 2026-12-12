package com.keepsake.server.persistence.sync

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntitySyncMapperTest {

    @Test
    fun `an entity payload normalizes its name and keeps aliases`() {
        val row = EntitySyncMapper.newRow(
            UUID.randomUUID(), UUID.randomUUID(), Instant.EPOCH,
            mapOf("kind" to "ORG", "canonicalName" to "Acme Corp", "aliases" to "Acme\nACME", "confidence" to "0.8"),
        )
        assertEquals("acme corp", row.normalizedName)
        assertEquals(listOf("Acme", "ACME"), row.aliases)
        assertEquals("0.8", EntitySyncMapper.payload(row)["confidence"])
    }
}
