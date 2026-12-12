package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncConflict
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncOutcomeStatus
import com.keepsake.server.domain.sync.SyncResourceType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncOutcomeCodecTest {
    private val codec = SyncOutcomeCodec(ObjectMapper().registerKotlinModule())
    private val id = UUID.randomUUID()

    @Test
    fun `a conflict outcome survives the round trip`() {
        val conflict = SyncConflict(
            SyncResourceType.DOCUMENT, id, 1L, 2L,
            mapOf("title" to "Server"), mapOf("title" to "Client"), setOf("title"), false,
        )
        val original = SyncOutcome("op-1", SyncOutcomeStatus.CONFLICT, 2L, conflict)
        val decoded = codec.decode(codec.encode(original))
        assertEquals(original, decoded)
        assertEquals(setOf("title"), decoded.conflict?.changedFields)
    }
}
