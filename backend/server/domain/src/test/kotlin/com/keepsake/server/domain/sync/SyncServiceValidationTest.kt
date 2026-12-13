package com.keepsake.server.domain.sync

import io.mockk.every
import io.mockk.mockk
import io.mockk.just
import io.mockk.runs
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException

class SyncServiceValidationTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val resource = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun deviceService(deviceId: UUID, active: Boolean): DeviceService {
        val repository = object : DeviceRepository {
            val device = Device(deviceId, owner, "Phone", "android", "1.0", now, now, active)
            override fun findById(id: UUID) = device.takeIf { it.id == id }
            override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
            override fun save(saved: Device) = saved
        }
        return DeviceService(repository)
    }

    private fun service(store: SyncStore, devices: DeviceService) =
        SyncService(store, devices, InlineTransactions, SyncCursorCodec("secret")) { now }

    @Test
    fun `an inactive device rejects every push`() {
        val store = mockk<SyncStore>(relaxed = true)
        val service = service(store, deviceService(device, active = false))

        assertThrows(ForbiddenException::class.java) {
            service.push(owner, SyncPushBatch(device, 1, listOf(
                SyncOperation("op-1", SyncResourceType.DOCUMENT, resource, SyncOperationType.UPSERT, 0L, 1, mapOf("title" to "Lease"))
            )))
        }
    }

    @Test
    fun `an empty batch is rejected before a device check`() {
        val store = mockk<SyncStore>(relaxed = true)
        val service = service(store, deviceService(device, true))

        assertThrows(BadRequestException::class.java) {
            service.push(owner, SyncPushBatch(device, 1, emptyList()))
        }
    }

    @Test
    fun `a persisted duplicate operation returns the stored outcome`() {
        val stored = SyncOutcome("op-1", SyncOutcomeStatus.ALREADY_APPLIED, 7L)
        val store = mockk<SyncStore>(relaxed = true)
        every { store.processed(owner, "op-1") } returns stored
        val service = service(store, deviceService(device, true))

        val operation = SyncOperation("op-1", SyncResourceType.DOCUMENT, resource, SyncOperationType.UPSERT, 0L, 1, mapOf("title" to "Lease"))
        val result = service.push(owner, SyncPushBatch(device, 1, listOf(operation)))

        assertEquals(stored, result.outcomes.single())
        verify(exactly = 0) { store.recordProcessed(any(), any(), any(), any()) }
    }

    @Test
    fun `an invalid operation payload is rejected without writing a new resource`() {
        val store = mockk<SyncStore>(relaxed = true)
        every { store.processed(owner, "op-1") } returns null
        every { store.recordProcessed(any(), any(), any(), any()) } just runs
        val service = service(store, deviceService(device, true))

        val operation = SyncOperation(
            "op-1",
            SyncResourceType.DOCUMENT,
            resource,
            SyncOperationType.UPSERT,
            0L,
            1,
            mapOf("title" to "", "documentType" to "PDF"),
        )
        val result = service.push(owner, SyncPushBatch(device, 1, listOf(operation)))
        val outcome = result.outcomes.single()

        assertEquals(SyncOutcomeStatus.VALIDATION_REJECTED, outcome.status)
        assertEquals("SYNC_PAYLOAD_INVALID", outcome.code)
        verify(exactly = 0) { store.create(any(), any(), any(), any(), any()) }
    }
}
