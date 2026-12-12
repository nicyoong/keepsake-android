package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
class SyncServiceCreateTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val resource = UUID.randomUUID()

    private class TestDevices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(device: Device) = device
    }

    @Test
    fun `a new document is stored with its client id and version one`() {
        val store = mockk<SyncStore>()
        every { store.processed(owner, "op-1") } returns null
        every { store.create(owner, SyncResourceType.DOCUMENT, resource, any(), any()) } returns
            ResourceSnapshot(SyncResourceType.DOCUMENT, resource, 1L, false, mapOf("title" to "Lease"))
        every { store.appendChange(any(), any(), any(), any()) } returns Unit
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val devices = TestDevices(Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH))
        val service = SyncService(store, DeviceService(devices), InlineTransactions, SyncCursorCodec("test")) { Instant.EPOCH }
        val operation = SyncOperation(
            "op-1", SyncResourceType.DOCUMENT, resource, SyncOperationType.UPSERT, 0L, 1,
            mapOf("title" to "Lease", "originalFilename" to "lease.pdf", "mimeType" to "application/pdf", "documentType" to "PDF"),
        )
        val outcome = service.push(owner, SyncPushBatch(device, 1, listOf(operation))).outcomes.single()
        assertEquals(SyncOutcomeStatus.ACCEPTED, outcome.status)
        assertEquals(1L, outcome.resourceVersion)
        verify { store.appendChange(owner, any(), SyncChangeType.CREATED, any()) }
        verify { store.recordProcessed(owner, "op-1", outcome, any()) }
    }
}

object InlineTransactions : SyncTransactions {
    override fun <T> run(block: () -> T): T = block()
}
