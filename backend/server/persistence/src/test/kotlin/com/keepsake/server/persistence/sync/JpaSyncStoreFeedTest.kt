package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.ResourceSnapshot
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.SyncResourceType
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JpaSyncStoreFeedTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val changeRows = mockk<ChangeLogJpaRepository>()
    private val deviceRows = mockk<DeviceJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), changeRows, deviceRows, SyncOutcomeCodec(mapper), mapper,
        mockk(), mockk(), mockk(), mockk(),
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")

    @Test
    fun `appendChange stores the full snapshot`() {
        val saved = slot<ChangeLogJpaEntity>()
        every { changeRows.save(capture(saved)) } answers { firstArg() }
        store.appendChange(
            owner,
            ResourceSnapshot(SyncResourceType.DOCUMENT, id, 2, false, mapOf("title" to "Lease")),
            SyncChangeType.UPDATED,
            now,
        )
        assertEquals("DOCUMENT", saved.captured.resourceType)
        assertEquals("UPDATED", saved.captured.changeType)
        assertTrue(saved.captured.payload.contains("Lease"))
    }

    @Test
    fun `changes maps stored rows to the feed`() {
        every { changeRows.findByOwnerIdAndSequenceGreaterThanOrderBySequenceAsc(owner, 4, any()) } returns listOf(
            ChangeLogJpaEntity(
                sequence = 5,
                ownerId = owner,
                resourceType = "DOCUMENT",
                resourceId = id,
                resourceVersion = 2,
                changeType = "CREATED",
                changedAt = now,
                deleted = false,
                payload = """{"title":"Lease"}""",
            ),
        )
        val change = store.changes(owner, 4, 10).single()
        assertEquals(5L, change.sequence)
        assertEquals("Lease", change.payload["title"])
    }

    @Test
    fun `latestSequence and lastSuccessfulSync come from storage`() {
        every { changeRows.latestSequence(owner) } returns 9L
        every { deviceRows.findFirstByAccountIdAndLastSyncAtNotNullOrderByLastSyncAtDesc(owner) } returns
            DeviceJpaEntity(accountId = owner, lastSyncAt = now)
        assertEquals(9L, store.latestSequence(owner))
        assertEquals(now, store.lastSuccessfulSync(owner))
    }
}
