package com.keepsake.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire models of the server contract. They stay in this module and never reach Compose
 * or Room. Instants and dates travel as ISO 8601 strings.
 */
@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val displayName: String,
)

@Serializable
data class LoginRequestDto(val email: String, val password: String)

@Serializable
data class RefreshRequestDto(@SerialName("refreshToken") val refreshToken: String)

@Serializable
data class LogoutRequestDto(@SerialName("refreshToken") val refreshToken: String)

@Serializable
data class AccountDto(
    val id: String,
    val email: String,
    val displayName: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class AuthResponseDto(
    val tokenType: String,
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: String,
    val refreshTokenExpiresAt: String,
    val user: AccountDto,
)

