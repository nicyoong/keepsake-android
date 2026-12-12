package com.keepsake.server.api.sync

import com.keepsake.server.api.userId
import com.keepsake.server.domain.sync.DeviceService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/devices")
@Tag(name = "Devices")
class DeviceController(private val devices: DeviceService) {

    @PostMapping
    fun register(
        authentication: Authentication,
        @Valid @RequestBody request: RegisterDeviceRequest,
    ): ResponseEntity<DeviceResponse> {
        val device = devices.register(
            authentication.userId(), request.deviceId, request.name, request.platform, request.appVersion,
        )
        return ResponseEntity.status(HttpStatus.CREATED).body(DeviceResponse.from(device))
    }

    @GetMapping
    fun list(authentication: Authentication): List<DeviceResponse> =
        devices.list(authentication.userId()).map(DeviceResponse::from)

    @DeleteMapping("/{deviceId}")
    fun deactivate(authentication: Authentication, @PathVariable deviceId: UUID): ResponseEntity<Void> {
        devices.deactivate(authentication.userId(), deviceId)
        return ResponseEntity.noContent().build()
    }
}
