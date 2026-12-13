package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DeviceServiceEdgeTest {
    private val now = Instant.parse("2026-03-01T10:00:00Z")
    private val owner = UUID.randomUUID()

    private class FakeDevices : DeviceRepository {
        val rows = linkedMapOf<UUID, Device>()
        override fun findById(id: UUID): Device? = rows[id]
        override fun findAll(accountId: UUID) = rows.values.filter { it.accountId == accountId }
        override fun save(device: Device) = device.also { rows[it.id] = it }
    }

    @Test
    fun `an overlong device name is rejected`() {
        val service = DeviceService(FakeDevices())
        assertThrows(BadRequestException::class.java) {
            service.register(owner, UUID.randomUUID(), "x".repeat(121), "android", "1.0", now)
        }
    }

    @Test
    fun `re registration reactivates and updates the client device`() {
        val service = DeviceService(FakeDevices())
        val id = UUID.randomUUID()
        service.register(owner, id, "Pixel", "android", "1.0", now)
        service.deactivate(owner, id, now.plusSeconds(5))
        val reactivated = service.register(owner, id, "Pixel 7", "android", "2.0", now.plusSeconds(10))
        assertTrue(reactivated.active)
        assertEquals("Pixel 7", reactivated.name)
        assertEquals("2.0", reactivated.appVersion)
    }

    @Test
    fun `a missing device cannot be required`() {
        val service = DeviceService(FakeDevices())
        assertThrows(ForbiddenException::class.java) { service.requireActive(owner, UUID.randomUUID()) }
    }

    @Test
    fun `an inactive device is not returned by requireActive`() {
        val service = DeviceService(FakeDevices())
        val id = UUID.randomUUID()
        service.register(owner, id, "Pixel", "android", "1.0", now)
        service.deactivate(owner, id, now.plusSeconds(5))
        assertThrows(ForbiddenException::class.java) { service.requireActive(owner, id) }
    }

    @Test
    fun `list orders by registration time then id`() {
        val service = DeviceService(FakeDevices())
        val first = service.register(owner, UUID.randomUUID(), "A", "android", "1.0", now)
        val second = service.register(owner, UUID.randomUUID(), "B", "android", "1.0", now.plusSeconds(1))
        assertEquals(listOf(first.id, second.id), service.list(owner).map { it.id })
    }
}
