package com.keepsake.server.api.auth

import com.keepsake.server.security.AuthService
import com.keepsake.server.security.DeviceContext
import io.swagger.v3.oas.annotations.tags.Tag
import com.keepsake.server.api.userId
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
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

    @GetMapping("/sessions")
    fun sessions(authentication: Authentication): List<SessionResponse> {
        val current = (authentication as? JwtAuthenticationToken)?.token?.getClaimAsString("sid")
        return auth.listSessions(authentication.userId()).map { SessionResponse.from(it, it.id.toString() == current) }
    }

    @DeleteMapping("/sessions/{sessionId}")
    fun revokeSession(authentication: Authentication, @PathVariable sessionId: UUID): ResponseEntity<Void> {
        auth.revokeSession(authentication.userId(), sessionId)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/sessions")
    fun revokeAllSessions(authentication: Authentication): ResponseEntity<Void> {
        auth.revokeAllSessions(authentication.userId())
        return ResponseEntity.noContent().build()
    }
}
