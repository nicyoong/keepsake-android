package com.keepsake.server.common

import java.time.Instant

/** One field level validation failure. */
data class FieldErrorDetail(val field: String, val message: String)

/**
 * The single error shape of the API. Security filters and controllers both write it,
 * so a client parses one structure for every failure.
 */
data class ErrorResponse(
    val code: String,
    val message: String,
    val status: Int,
    val fieldErrors: List<FieldErrorDetail> = emptyList(),
    val correlationId: String? = null,
    val timestamp: Instant = Instant.now(),
)
