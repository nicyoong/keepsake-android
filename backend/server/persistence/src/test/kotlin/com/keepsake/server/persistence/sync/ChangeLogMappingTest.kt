package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.SyncResourceType
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChangeLogMappingTest {
    private val mapper = ObjectMapper().registerKotlinModule()

    @Test
    fun `a change row keeps its sequence and payload`() {
        val id = UUID.randomUUID()
        val row = ChangeLogJpaEntity(
            sequence = 7L, ownerId = UUID.randomUUID(), resourceType = "DOCUMENT",
            resourceId = id, resourceVersion = 2L, changeType = "DELETED",
            changedAt = Instant.EPOCH, deleted = true, payload = """{"title":null}""",
        )
        val change = row.toDomain(mapper)
        assertEquals(7L, change.sequence)
        assertEquals(SyncResourceType.DOCUMENT, change.resourceType)
        assertEquals(SyncChangeType.DELETED, change.changeType)
        assertTrue(change.deleted)
    }
}
