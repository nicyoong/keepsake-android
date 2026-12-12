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

@Serializable
data class FieldErrorDto(val field: String, val message: String)

@Serializable
data class ApiErrorDto(
    val code: String,
    val message: String,
    val status: Int,
    val fieldErrors: List<FieldErrorDto> = emptyList(),
    val correlationId: String? = null,
    val timestamp: String? = null,
)

@Serializable
data class PageDto<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val total: Long,
    val hasNext: Boolean,
)

@Serializable
data class DocumentDto(
    val id: String,
    val clientId: String? = null,
    val title: String,
    val originalFilename: String,
    val mimeType: String,
    val fileSize: Long? = null,
    val documentType: String,
    val creationDate: String? = null,
    val lastModifiedAt: String? = null,
    val processingStatus: String,
    val tags: List<String> = emptyList(),
    val createdAt: String,
    val updatedAt: String,
    val version: Long,
)

@Serializable
data class CreateDocumentRequestDto(
    val title: String,
    val originalFilename: String,
    val mimeType: String,
