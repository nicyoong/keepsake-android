package com.keepsake.server.api.auth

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
)

data class LoginRequest(
    @field:NotBlank @field:Email @field:Size(max = 320) val email: String,
    @field:NotBlank val password: String,
)

data class RefreshRequest(@field:NotBlank val refreshToken: String)

data class LogoutRequest(@field:NotBlank val refreshToken: String)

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
