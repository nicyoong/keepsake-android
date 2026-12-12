package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncServiceDependencyTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()

    private class Devices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(device: Device) = device
    }

    @Test
    fun `a relationship waits when an endpoint is not available`() {
        val store = mockk<SyncStore>()
        every { store.processed(owner, "op-1") } returns null
        every { store.dependencyExists(owner, SyncResourceType.DOCUMENT, any()) } returns true
        every { store.dependencyExists(owner, SyncResourceType.ENTITY, any()) } returns false
        every { store.recordProcessed(any(), any(), any(), any()) } returns Unit
        val service = SyncService(
            store,
            DeviceService(Devices(Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH))),
            InlineTransactions,
            SyncCursorCodec("test"),
        ) { Instant.EPOCH }
        val operation = SyncOperation(
            "op-1", SyncResourceType.RELATIONSHIP, UUID.randomUUID(), SyncOperationType.UPSERT, 0L, 1,
            mapOf(
                "sourceType" to "DOCUMENT", "sourceId" to UUID.randomUUID().toString(),
                "targetType" to "ENTITY", "targetId" to UUID.randomUUID().toString(),
                "relationshipType" to "REFERENCES",
            ),
        )
        val outcome = service.push(owner, SyncPushBatch(device, 1, listOf(operation))).outcomes.single()
        assertEquals(SyncOutcomeStatus.RETRYABLE_FAILURE, outcome.status)
        assertEquals("DEPENDENCY_MISSING", outcome.code)
    }
}
