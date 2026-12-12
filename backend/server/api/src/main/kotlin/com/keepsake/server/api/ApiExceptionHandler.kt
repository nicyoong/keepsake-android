package com.keepsake.server.api

import com.keepsake.server.common.DomainException
import com.keepsake.server.common.ErrorResponse
import com.keepsake.server.common.FieldErrorDetail
import com.keepsake.server.security.CorrelationIdFilter
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

/**
 * One error shape for every failure. Internal exception text is never returned, and a
 * correlation id ties the client report to the server log line.
 */
@RestControllerAdvice
class ApiExceptionHandler {

    private val log = LoggerFactory.getLogger(ApiExceptionHandler::class.java)

    @ExceptionHandler(DomainException::class)
    fun handleDomain(ex: DomainException): ResponseEntity<ErrorResponse> =
        respond(ex.status, ex.code, ex.message)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fields = ex.bindingResult.fieldErrors.map {
            FieldErrorDetail(it.field, it.defaultMessage ?: "is invalid")
        }
        return respond(400, "VALIDATION_FAILED", "The request contains invalid fields", fields)
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> =
        respond(400, "MALFORMED_REQUEST", "The identifier is not a valid value")

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> =
        respond(400, "MALFORMED_REQUEST", "The request body is not valid JSON")

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ErrorResponse> {
        log.error(
            "unhandled exception type={} correlationId={}",
            ex.javaClass.simpleName,
            MDC.get(CorrelationIdFilter.MDC_KEY),
        )
        return respond(500, "INTERNAL", "An unexpected error occurred")
    }

    private fun respond(
        status: Int,
        code: String,
        message: String,
        fieldErrors: List<FieldErrorDetail> = emptyList(),
    ): ResponseEntity<ErrorResponse> {
        val body = ErrorResponse(
            code = code,
            message = message,
            status = status,
            fieldErrors = fieldErrors,
            correlationId = MDC.get(CorrelationIdFilter.MDC_KEY),
        )
        return ResponseEntity.status(status).body(body)
    }

    companion object {
        val NOT_FOUND: HttpStatus = HttpStatus.NOT_FOUND
    }
}
