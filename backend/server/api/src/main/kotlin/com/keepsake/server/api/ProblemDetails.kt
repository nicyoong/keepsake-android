package com.keepsake.server.api

import com.keepsake.server.common.ApiError
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail

/**
 * Maps [ApiError] to Spring's RFC 7807 [ProblemDetail]. This is the framework
 * specific half of the error model; [ApiError] itself stays framework free.
 */
object ProblemDetails {
    fun of(error: ApiError): ProblemDetail {
        val status = HttpStatus.resolve(error.status) ?: HttpStatus.INTERNAL_SERVER_ERROR
        val pd = ProblemDetail.forStatus(status)
        pd.setProperty("code", error.code)
        pd.setProperty("type", "https://keepsake.dev/errors/${error.code.lowercase()}")
        pd.detail = error.detail
        return pd
    }
}
