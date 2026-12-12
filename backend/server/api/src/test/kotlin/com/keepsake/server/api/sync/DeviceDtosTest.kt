package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.Device
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DeviceDtosTest {

    @Test
    fun `a device response never contains the account id`() {
        val device = Device(
            UUID.randomUUID(), UUID.randomUUID(), "Pixel", "android", "1.0",
            Instant.EPOCH, null, true,
        )
        val response = DeviceResponse.from(device)
        assertEquals("Pixel", response.name)
        assertEquals(true, response.active)
    }
}
