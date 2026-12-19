package com.keepsake.server.api

import com.keepsake.server.common.ApiError
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Fallback error mapping for failures outside the domain error model. Exception text is
 * never returned, so internal details and stack information cannot leak to a client.
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(): ProblemDetail =
        ProblemDetails.of(
            ApiError(
                code = "BAD_REQUEST",
                detail = "The request is not valid",
                status = HttpStatus.BAD_REQUEST.value(),
            )
        )

    @ExceptionHandler(Exception::class)
    fun handleGeneric(): ProblemDetail =
        ProblemDetails.of(
            ApiError(
                code = "INTERNAL",
                detail = "An unexpected error occurred",
                status = HttpStatus.INTERNAL_SERVER_ERROR.value(),
            )
        )
}
