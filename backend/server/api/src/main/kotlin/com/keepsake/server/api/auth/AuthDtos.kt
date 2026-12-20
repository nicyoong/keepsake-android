package com.keepsake.server.api.auth

import com.keepsake.server.domain.account.AuthSession
import com.keepsake.server.domain.account.User
import com.keepsake.server.security.AuthResult
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class RegisterRequest(
    @field:NotBlank @field:Email @field:Size(max = 320) val email: String,
    @field:NotBlank @field:Size(min = 12, max = 128) val password: String,
    @field:NotBlank @field:Size(max = 120) val displayName: String,
    @field:Size(max = 120) val deviceId: String? = null,
    @field:Size(max = 120) val deviceName: String? = null,
    @field:Size(max = 40) val clientVersion: String? = null,
)

data class LoginRequest(
    @field:NotBlank @field:Email @field:Size(max = 320) val email: String,
    @field:NotBlank val password: String,
    @field:Size(max = 120) val deviceId: String? = null,
    @field:Size(max = 120) val deviceName: String? = null,
    @field:Size(max = 40) val clientVersion: String? = null,
)

data class RefreshRequest(@field:NotBlank val refreshToken: String)

data class LogoutRequest(@field:NotBlank val refreshToken: String)

data class PasswordResetRequest(
    @field:NotBlank @field:Email @field:Size(max = 320) val email: String,
)

data class PasswordResetConfirmRequest(
    @field:NotBlank @field:Size(min = 32, max = 200) val token: String,
    @field:NotBlank @field:Size(min = 12, max = 128) val newPassword: String,
)

/** The public account view. The password hash is never part of a response. */
data class AccountResponse(
    val id: UUID,
    val email: String,
    val displayName: String,
    val status: String,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(user: User) = AccountResponse(
            id = user.id,
            email = user.email,
            displayName = user.displayName,
            status = user.status.name,
            createdAt = user.createdAt,
            updatedAt = user.updatedAt,
        )
    }
}

data class SessionResponse(
    val id: UUID,
    val deviceId: String?,
    val deviceName: String,
    val clientVersion: String,
    val createdAt: Instant,
    val lastUsedAt: Instant,
    val expiresAt: Instant,
    val current: Boolean,
) {
    companion object {
        fun from(session: AuthSession, current: Boolean) = SessionResponse(
            session.id, session.deviceId, session.deviceName, session.clientVersion,
            session.createdAt, session.lastUsedAt, session.expiresAt, current,
        )
    }
}

data class AuthResponse(
    val tokenType: String,
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshTokenExpiresAt: Instant,
    val user: AccountResponse,
) {
    companion object {
        fun from(result: AuthResult) = AuthResponse(
            tokenType = "Bearer",
            accessToken = result.accessToken,
            refreshToken = result.refreshToken,
            accessTokenExpiresAt = result.accessTokenExpiresAt,
            refreshTokenExpiresAt = result.refreshTokenExpiresAt,
            user = AccountResponse.from(result.user),
        )
    }
}
