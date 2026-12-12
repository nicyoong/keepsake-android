package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID

/** A registered client. The id identifies a device, never an authenticated caller. */
data class Device(
    val id: UUID,
    val accountId: UUID,
    val name: String,
    val platform: String,
    val appVersion: String,
    val registeredAt: Instant,
    val lastSyncAt: Instant? = null,
    val active: Boolean = true,
)

interface DeviceRepository {
    fun findById(id: UUID): Device?
    fun findAll(accountId: UUID): List<Device>
    fun save(device: Device): Device
}

class DeviceService(private val devices: DeviceRepository) {

    fun register(
        accountId: UUID,
        deviceId: UUID,
        name: String,
        platform: String,
        appVersion: String,
        now: Instant = Instant.now(),
    ): Device {
        val cleanName = requireText(name, "name", 120)
        val cleanPlatform = requireText(platform, "platform", 40)
        val cleanVersion = requireText(appVersion, "appVersion", 40)
        val existing = devices.findById(deviceId)
        if (existing != null && existing.accountId != accountId) {
            throw ForbiddenException("DEVICE_NOT_OWNED", "This device belongs to another account")
        }
        val device = if (existing == null) {
            Device(deviceId, accountId, cleanName, cleanPlatform, cleanVersion, now)
        } else {
            existing.copy(name = cleanName, platform = cleanPlatform, appVersion = cleanVersion, active = true)
        }
        return devices.save(device)
    }

    fun list(accountId: UUID): List<Device> =
        devices.findAll(accountId).sortedWith(compareBy({ it.registeredAt }, { it.id }))

    fun deactivate(accountId: UUID, deviceId: UUID, now: Instant = Instant.now()): Device {
        val device = devices.findById(deviceId)
            ?.takeIf { it.accountId == accountId }
            ?: throw NotFoundException("DEVICE_NOT_FOUND", "Device not found")
        return devices.save(device.copy(active = false, lastSyncAt = now))
    }

    fun requireActive(accountId: UUID, deviceId: UUID): Device {
        val device = devices.findById(deviceId)
            ?.takeIf { it.accountId == accountId && it.active }
            ?: throw ForbiddenException("DEVICE_INACTIVE", "The device is not active for this account")
        return device
    }


    private fun requireText(value: String, field: String, max: Int): String {
        val clean = value.trim()
        if (clean.isEmpty()) throw BadRequestException("VALIDATION_FAILED", "$field must not be blank")
        if (clean.length > max) throw BadRequestException("VALIDATION_FAILED", "$field is too long")
        return clean
    }
}
