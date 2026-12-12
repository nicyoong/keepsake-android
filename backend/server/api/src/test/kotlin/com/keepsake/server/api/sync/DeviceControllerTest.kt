package com.keepsake.server.api.sync

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.sync.Device
import com.keepsake.server.domain.sync.DeviceService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class DeviceControllerTest {
    private val devices = mockk<DeviceService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val principal = UsernamePasswordAuthenticationToken(owner.toString(), null)
    private val device = Device(id, owner, "Pixel", "android", "1.0", Instant.EPOCH, null, true)
    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(DeviceController(devices))
    }

    @Test
    fun `a register request returns the device without its account`() {
        every { devices.register(owner, id, "Pixel", "android", "1.0", any()) } returns device
        mvc.perform(
            post("/api/v1/devices").principal(principal).contentType(MediaType.APPLICATION_JSON)
                .content("""{"deviceId":"$id","name":"Pixel","platform":"android","appVersion":"1.0"}"""),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.accountId").doesNotExist())
    }

    @Test
    fun `deactivation uses the authenticated account`() {
        every { devices.deactivate(owner, id, any()) } returns device.copy(active = false)
        mvc.perform(delete("/api/v1/devices/$id").principal(principal))
            .andExpect(status().isNoContent)
        verify { devices.deactivate(owner, id, any()) }
    }
}
