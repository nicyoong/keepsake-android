package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.Device
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class RegisterDeviceRequest(
    @field:NotNull val deviceId: UUID,
    @field:NotBlank @field:Size(max = 120) val name: String,
    @field:NotBlank @field:Size(max = 40) val platform: String,
    @field:NotBlank @field:Size(max = 40) val appVersion: String,
)

data class DeviceResponse(
    val id: UUID,
    val name: String,
    val platform: String,
    val appVersion: String,
    val registeredAt: Instant,
    val lastSyncAt: Instant?,
    val active: Boolean,
) {
    companion object {
        fun from(device: Device) = DeviceResponse(
            device.id, device.name, device.platform, device.appVersion,
            device.registeredAt, device.lastSyncAt, device.active,
        )
    }
}
