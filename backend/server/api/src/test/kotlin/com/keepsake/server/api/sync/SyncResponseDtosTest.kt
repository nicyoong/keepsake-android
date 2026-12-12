package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.SyncConflict
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncOutcomeStatus
import com.keepsake.server.domain.sync.SyncResourceType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncResponseDtosTest {

    @Test
    fun `a conflict response keeps both payloads`() {
        val id = UUID.randomUUID()
        val conflict = SyncConflict(
            SyncResourceType.DOCUMENT, id, 1L, 2L,
            mapOf("title" to "Server"), mapOf("title" to "Client"), setOf("title"), false,
        )
        val response = SyncOutcome("op-1", SyncOutcomeStatus.CONFLICT, 2L, conflict).toResponse()
        assertEquals(SyncOutcomeStatus.CONFLICT, response.status)
        assertEquals("Server", response.conflict?.serverPayload?.get("title"))
        assertEquals(setOf("title"), response.conflict?.changedFields)
    }
}
