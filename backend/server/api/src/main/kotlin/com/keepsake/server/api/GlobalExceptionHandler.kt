package com.keepsake.server.api

import com.keepsake.server.common.ApiError
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: IllegalArgumentException): ProblemDetail =
        ProblemDetails.of(
            ApiError(
                code = "BAD_REQUEST",
                detail = ex.message ?: "Bad request",
                status = HttpStatus.BAD_REQUEST.value(),
            )
        )

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ProblemDetail =
        ProblemDetails.of(
            ApiError(
                code = "INTERNAL",
                detail = ex.message ?: "Internal error",
                status = HttpStatus.INTERNAL_SERVER_ERROR.value(),
            )
        )
}
