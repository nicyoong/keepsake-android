package com.keepsake.server.domain.sync

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SyncOutcomeTest {
    private val id = UUID.randomUUID()

    @Test
    fun `accepted outcome has no conflict`() {
        val outcome = SyncOutcome("op-1", SyncOutcomeStatus.ACCEPTED, 4L)
        assertEquals(4L, outcome.resourceVersion)
        assertNull(outcome.conflict)
    }

    @Test
    fun `conflict keeps both payloads and the changed fields`() {
        val conflict = SyncConflict(
            SyncResourceType.EVENT,
            id,
            2L,
            3L,
            mapOf("title" to "Server"),
            mapOf("title" to "Client"),
            setOf("title"),
            deleted = false,
        )
        val outcome = SyncOutcome("op-2", SyncOutcomeStatus.CONFLICT, 3L, conflict)
        assertEquals("Server", outcome.conflict?.serverPayload?.get("title"))
        assertEquals("Client", outcome.conflict?.clientPayload?.get("title"))
        assertEquals(3L, outcome.resourceVersion)
    }

    @Test
    fun `batch result keeps one outcome per operation`() {
        val result = SyncBatchResult(
            listOf(
                SyncOutcome("a", SyncOutcomeStatus.ACCEPTED, 1L),
                SyncOutcome("b", SyncOutcomeStatus.VALIDATION_REJECTED, code = "SYNC_PAYLOAD_INVALID"),
            ),
            Instant.parse("2026-01-01T00:00:00Z"),
        )
        assertEquals(2, result.outcomes.size)
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), result.serverTime)
    }
}
