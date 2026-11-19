package com.keepsake.server.common

/**
 * A plain error model, no framework dependencies. The API module maps
 * this to [org.springframework.http.ProblemDetail].
 */
data class ApiError(
    val code: String,
    val detail: String,
    val status: Int,
)
