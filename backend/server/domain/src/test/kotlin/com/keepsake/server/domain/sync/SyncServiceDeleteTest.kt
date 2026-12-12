package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncServiceDeleteTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val id = UUID.randomUUID()

    private class Devices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(device: Device) = device
    }

    private fun service(store: SyncStore) = SyncService(
        store,
        DeviceService(Devices(Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH))),
        InlineTransactions,
        SyncCursorCodec("test"),
    ) { Instant.EPOCH }

    private fun operation(base: Long = 2L) = SyncOperation(
        "del-1", SyncResourceType.DOCUMENT, id, SyncOperationType.DELETE, base, 1,
        mapOf("title" to "Old"),
    )

    @Test
    fun `a delete tombstones the row and records a deletion change`() {
        val store = mockk<SyncStore>()
        val current = ResourceSnapshot(SyncResourceType.DOCUMENT, id, 2L, false, mapOf("title" to "Old"))
        every { store.processed(owner, "del-1") } returns null
        every { store.find(owner, SyncResourceType.DOCUMENT, id) } returns current
        every { store.delete(owner, SyncResourceType.DOCUMENT, id, 2L, any()) } returns current.copy(version = 3L, deleted = true)
        every { store.appendChange(any(), any(), any(), any()) } returns Unit
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val outcome = service(store).push(owner, SyncPushBatch(device, 1, listOf(operation()))).outcomes.single()
        assertEquals(SyncOutcomeStatus.ACCEPTED, outcome.status)
        assertEquals(3L, outcome.resourceVersion)
        verify { store.appendChange(owner, any(), SyncChangeType.DELETED, any()) }
    }

    @Test
    fun `a repeated operation returns the stored result without a second delete`() {
        val store = mockk<SyncStore>()
        every { store.processed(owner, "del-2") } returns SyncOutcome("del-2", SyncOutcomeStatus.ACCEPTED, 3L)
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val repeated = operation().copy(operationId = "del-2")
        val outcome = service(store).push(owner, SyncPushBatch(device, 1, listOf(repeated))).outcomes.single()
        assertEquals(SyncOutcomeStatus.ACCEPTED, outcome.status)
        verify(exactly = 0) { store.delete(any(), any(), any(), any(), any()) }
    }
}
