package com.keepsake.server.security

import com.fasterxml.jackson.databind.ObjectMapper
import com.keepsake.server.common.ErrorResponse
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.stereotype.Component

/** Writes the shared error body from a filter, where no controller advice runs. */
@Component
class SecurityErrorWriter(private val objectMapper: ObjectMapper) {

    fun write(response: HttpServletResponse, status: Int, code: String, message: String) {
        if (response.isCommitted) return
        response.status = status
        response.contentType = "application/json"
        response.characterEncoding = "UTF-8"
        val body = ErrorResponse(
            code = code,
            message = message,
            status = status,
            correlationId = MDC.get(CorrelationIdFilter.MDC_KEY),
        )
        objectMapper.writeValue(response.writer, body)
    }
}
