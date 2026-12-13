package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncOutcomeStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaSyncStoreIdempotencyTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val codec = SyncOutcomeCodec(mapper)
    private val processedRows = mockk<ProcessedOperationJpaRepository>()
    private val store = JpaSyncStore(
        processedRows, mockk(), mockk(), codec, mapper,
        mockk(), mockk(), mockk(), mockk(),
    )
    private val owner = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val outcome = SyncOutcome("op-1", SyncOutcomeStatus.ACCEPTED, resourceVersion = 2)

    @Test
    fun `processed decodes a stored outcome`() {
        every { processedRows.findById(ProcessedOperationId(owner, "op-1")) } returns Optional.of(
            ProcessedOperationJpaEntity(owner, "op-1", codec.encode(outcome), now),
        )
        assertEquals(outcome, store.processed(owner, "op-1"))
    }

    @Test
    fun `processed returns null for an unknown operation`() {
        every { processedRows.findById(ProcessedOperationId(owner, "op-2")) } returns Optional.empty()
        assertNull(store.processed(owner, "op-2"))
    }

    @Test
    fun `recordProcessed stores the encoded outcome`() {
        val saved = slot<ProcessedOperationJpaEntity>()
        every { processedRows.save(capture(saved)) } answers { firstArg() }
        store.recordProcessed(owner, "op-1", outcome, now)
        assertEquals(owner, saved.captured.accountId)
        assertEquals(outcome, codec.decode(saved.captured.outcome))
    }
}
