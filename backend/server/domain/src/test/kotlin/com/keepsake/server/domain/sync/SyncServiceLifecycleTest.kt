package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import com.keepsake.server.common.BadRequestException

class SyncServiceLifecycleTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val resource = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private class Devices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(saved: Device) = saved
    }

    private fun service(store: SyncStore) = SyncService(
        store,
        DeviceService(Devices(Device(device, owner, "Phone", "android", "1.0", now, now))),
        InlineTransactions,
        SyncCursorCodec("secret"),
    ) { now }

    @Test
    fun `pull uses the encoded cursor and reports another page`() {
        val cursor = SyncCursorCodec("secret").encode(owner, 10L)
        val page = listOf(
            SyncChange(11L, SyncResourceType.DOCUMENT, resource, 2L, SyncChangeType.UPDATED, owner, now, false, mapOf("title" to "Lease")),
            SyncChange(12L, SyncResourceType.DOCUMENT, resource, 3L, SyncChangeType.UPDATED, owner, now, false, mapOf("title" to "Renewal")),
            SyncChange(13L, SyncResourceType.DOCUMENT, resource, 4L, SyncChangeType.DELETED, owner, now, true, emptyMap()),
        )
        val store = mockk<SyncStore>()
        every { store.changes(owner, 10L, 3) } returns page
        every { store.latestSequence(owner) } returns 20L

        val result = service(store).pull(owner, cursor, 2)

        assertEquals(2, result.changes.size)
        assertEquals(true, result.hasMore)
        assertEquals(20L, result.latestSequence)
        assertEquals(SyncCursorCodec("secret").encode(owner, 12L), result.nextCursor)
    }

    @Test
    fun `pull rejects a limit outside one to two hundred`() {
        val store = mockk<SyncStore>(relaxed = true)
        assertThrows(BadRequestException::class.java) { service(store).pull(owner, "", 0) }
        assertThrows(BadRequestException::class.java) { service(store).pull(owner, "", 201) }
    }

    @Test
    fun `status returns latest sequence and last successful sync`() {
        val store = mockk<SyncStore>()
        every { store.latestSequence(owner) } returns 42L
        every { store.lastSuccessfulSync(owner) } returns now

        val result = service(store).status(owner)

        assertEquals(42L, result.latestSequence)
        assertEquals(now, result.serverTime)
        assertEquals(now, result.lastSuccessfulSyncAt)
    }

    @Test
    fun `a delete against a missing resource is accepted without a change`() {
        val store = mockk<SyncStore>()
        every { store.processed(owner, "delete") } returns null
        every { store.find(owner, SyncResourceType.DOCUMENT, resource) } returns null
        every { store.recordProcessed(any(), any(), any(), any()) } answers { }
        val operation = SyncOperation("delete", SyncResourceType.DOCUMENT, resource, SyncOperationType.DELETE, 1L, 1)

        val result = service(store).push(owner, SyncPushBatch(device, 1, listOf(operation))).outcomes.single()

        assertEquals(SyncOutcomeStatus.ACCEPTED, result.status)
        assertEquals(null, result.resourceVersion)
    }

    @Test
    fun `a stale delete produces a conflict with the server payload`() {
        val current = ResourceSnapshot(SyncResourceType.DOCUMENT, resource, 4L, false, mapOf("title" to "Current"))
        val store = mockk<SyncStore>()
        every { store.processed(owner, "delete") } returns null
        every { store.find(owner, SyncResourceType.DOCUMENT, resource) } returns current
        every { store.recordProcessed(any(), any(), any(), any()) } answers { }
        val operation = SyncOperation("delete", SyncResourceType.DOCUMENT, resource, SyncOperationType.DELETE, 3L, 1)

        val result = service(store).push(owner, SyncPushBatch(device, 1, listOf(operation))).outcomes.single()

        assertEquals(SyncOutcomeStatus.CONFLICT, result.status)
        assertEquals(setOf("title"), result.conflict?.changedFields)
    }
}
