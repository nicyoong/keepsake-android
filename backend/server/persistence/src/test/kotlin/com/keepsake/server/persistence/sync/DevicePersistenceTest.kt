package com.keepsake.server.persistence.sync

import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DevicePersistenceTest {

    @Test
    fun `a stored device maps back to the domain`() {
        val id = UUID.randomUUID()
        val account = UUID.randomUUID()
        val row = DeviceJpaEntity(id, account, "Pixel", "android", "1.0", Instant.EPOCH, null, true)
        val rows = mockk<DeviceJpaRepository>()
        every { rows.findById(id) } returns Optional.of(row)
        val device = JpaDeviceRepository(rows).findById(id)!!
        assertEquals(id, device.id)
        assertEquals(account, device.accountId)
        assertEquals(true, device.active)
    }
}
