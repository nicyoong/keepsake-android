package com.keepsake.server.domain.sync

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SyncOutcomeFactoryTest {
    private val id = UUID.randomUUID()
    private val operation = SyncOperation(
        "op-1", SyncResourceType.EVENT, id, SyncOperationType.UPSERT, 2L, 1,
        mapOf("title" to "Client", "eventDate" to "2026-05-01"),
    )

    @Test
    fun `conflict reports only the fields that differ`() {
        val current = ResourceSnapshot(
            SyncResourceType.EVENT, id, 3L, false,
            mapOf("title" to "Server", "eventDate" to "2026-05-01"),
        )
        val outcome = SyncOutcomeFactory.conflict(operation, current)
        assertEquals(SyncOutcomeStatus.CONFLICT, outcome.status)
        assertEquals(setOf("title"), outcome.conflict?.changedFields)
        assertEquals("Server", outcome.conflict?.serverPayload?.get("title"))
    }

    @Test
    fun `a deleted server row is marked in the conflict`() {
        val outcome = SyncOutcomeFactory.conflict(operation, ResourceSnapshot(SyncResourceType.EVENT, id, 4L, true, emptyMap()))
        assertTrue(outcome.conflict?.deleted == true)
        assertEquals(4L, outcome.resourceVersion)
    }
}
