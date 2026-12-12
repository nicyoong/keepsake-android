package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncServiceFailureTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()

    @Test
    fun `one failed operation does not fail its independent neighbour`() {
        val store = mockk<SyncStore>()
        every { store.processed(owner, any()) } returns null
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        every { store.create(owner, SyncResourceType.DOCUMENT, first, any(), any()) } throws
            IllegalStateException("database unavailable")
        every { store.create(owner, SyncResourceType.DOCUMENT, second, any(), any()) } returns
            ResourceSnapshot(SyncResourceType.DOCUMENT, second, 1L, false, emptyMap())
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        every { store.appendChange(any(), any(), any(), any()) } returns Unit
        val repository = object : DeviceRepository {
            val row = Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH)
            override fun findById(id: UUID) = row.takeIf { it.id == id }
            override fun findAll(accountId: UUID) = listOf(row)
            override fun save(device: Device) = device
        }
        val service = SyncService(
            store, DeviceService(repository), InlineTransactions, SyncCursorCodec("test"),
        ) { Instant.EPOCH }
        val payload = mapOf(
            "title" to "Lease", "originalFilename" to "lease.pdf",
            "mimeType" to "application/pdf", "documentType" to "PDF",
        )
        val operations = listOf(
            SyncOperation("op-1", SyncResourceType.DOCUMENT, first, SyncOperationType.UPSERT, 0, 1, payload),
            SyncOperation("op-2", SyncResourceType.DOCUMENT, second, SyncOperationType.UPSERT, 0, 1, payload),
        )

        val outcomes = service.push(owner, SyncPushBatch(device, 1, operations)).outcomes

        assertEquals(SyncOutcomeStatus.RETRYABLE_FAILURE, outcomes[0].status)
        assertEquals("SYNC_RETRY", outcomes[0].code)
        assertEquals(SyncOutcomeStatus.ACCEPTED, outcomes[1].status)
    }
}
