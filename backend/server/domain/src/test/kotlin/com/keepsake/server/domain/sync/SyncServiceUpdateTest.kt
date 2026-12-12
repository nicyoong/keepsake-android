package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncServiceUpdateTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val id = UUID.randomUUID()

    private class Devices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(device: Device) = device
    }

    private fun service(store: SyncStore): SyncService {
        val repo = Devices(Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH))
        return SyncService(store, DeviceService(repo), InlineTransactions, SyncCursorCodec("test")) { Instant.EPOCH }
    }

    private fun operation(base: Long) = SyncOperation(
        "op-$base", SyncResourceType.DOCUMENT, id, SyncOperationType.UPSERT, base, 1,
        mapOf("title" to "New", "originalFilename" to "lease.pdf", "mimeType" to "application/pdf", "documentType" to "PDF"),
    )

    @Test
    fun `a matching base version is accepted and becomes the next version`() {
        val store = mockk<SyncStore>()
        val current = ResourceSnapshot(SyncResourceType.DOCUMENT, id, 1L, false, mapOf("title" to "Old"))
        every { store.processed(owner, "op-1") } returns null
        every { store.find(owner, SyncResourceType.DOCUMENT, id) } returns current
        every { store.update(owner, SyncResourceType.DOCUMENT, id, 1L, any(), any()) } returns current.copy(version = 2L, payload = operation(1L).payload)
        every { store.appendChange(any(), any(), any(), any()) } returns Unit
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val outcome = service(store).push(owner, SyncPushBatch(device, 1, listOf(operation(1L)))).outcomes.single()
        assertEquals(SyncOutcomeStatus.ACCEPTED, outcome.status)
        assertEquals(2L, outcome.resourceVersion)
        verify { store.appendChange(owner, any(), SyncChangeType.UPDATED, any()) }
    }

    @Test
    fun `a stale base version keeps the server state and returns a conflict`() {
        val store = mockk<SyncStore>()
        val current = ResourceSnapshot(SyncResourceType.DOCUMENT, id, 3L, false, mapOf("title" to "Server"))
        every { store.processed(owner, "op-1") } returns null
        every { store.find(owner, SyncResourceType.DOCUMENT, id) } returns current
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val outcome = service(store).push(owner, SyncPushBatch(device, 1, listOf(operation(1L)))).outcomes.single()
        assertEquals(SyncOutcomeStatus.CONFLICT, outcome.status)
        assertEquals(3L, outcome.conflict?.serverVersion)
        verify(exactly = 0) { store.update(any(), any(), any(), any(), any(), any()) }
    }
}
