package com.keepsake.server.api.auth

import com.keepsake.server.security.AuthService
import com.keepsake.server.security.DeviceContext
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
class AuthController(private val auth: AuthService) {

    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<AuthResponse> {
        val device = DeviceContext(request.deviceId, request.deviceName ?: "", request.clientVersion ?: "")
        val result = auth.register(request.email, request.password, request.displayName, device)
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.from(result))
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): AuthResponse =
        AuthResponse.from(
            auth.login(request.email, request.password, DeviceContext(request.deviceId, request.deviceName ?: "", request.clientVersion ?: "")),
        )

    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody request: RefreshRequest): AuthResponse =
        AuthResponse.from(auth.refresh(request.refreshToken))

    @PostMapping("/logout")
    fun logout(@Valid @RequestBody request: LogoutRequest): ResponseEntity<Void> {
        auth.logout(request.refreshToken)
        return ResponseEntity.noContent().build()
    }
}
