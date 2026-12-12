package com.keepsake.server.domain.sync

import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DeviceServiceTest {
    private class FakeDevices : DeviceRepository {
        val rows = linkedMapOf<UUID, Device>()
        override fun findById(id: UUID): Device? = rows[id]
        override fun findAll(accountId: UUID): List<Device> = rows.values.filter { it.accountId == accountId }
        override fun save(device: Device): Device = device.also { rows[it.id] = it }
    }

    private val now = Instant.parse("2026-03-01T10:00:00Z")
    private val owner = UUID.randomUUID()
    private val service = DeviceService(FakeDevices())

    @Test
    fun `register keeps the client device id and lists only that account`() {
        val id = UUID.randomUUID()
        val registered = service.register(owner, id, " Pixel ", "android", "1.0", now)
        assertEquals(id, registered.id)
        assertEquals("Pixel", registered.name)
        assertEquals(1, service.list(owner).size)
        assertEquals(0, service.list(UUID.randomUUID()).size)
    }

    @Test
    fun `registering a device of another account is rejected`() {
        val id = UUID.randomUUID()
        service.register(owner, id, "Pixel", "android", "1.0", now)
        assertThrows(ForbiddenException::class.java) {
            service.register(UUID.randomUUID(), id, "Other", "android", "1.0", now)
        }
    }

    @Test
    fun `deactivate turns the device off and keeps it owned`() {
        val id = UUID.randomUUID()
        service.register(owner, id, "Pixel", "android", "1.0", now)
        val device = service.deactivate(owner, id, now.plusSeconds(5))
        assertFalse(device.active)
        assertThrows(NotFoundException::class.java) { service.deactivate(UUID.randomUUID(), id, now) }
    }

}
