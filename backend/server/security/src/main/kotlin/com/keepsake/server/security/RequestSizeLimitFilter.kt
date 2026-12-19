package com.keepsake.server.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Rejects a declared oversized body on JSON routes before authentication or parsing.
 * Upload parts carry raw bytes and enforce their own configured part limit.
 */
class RequestSizeLimitFilter(
    private val maxBytes: Long,
    private val errorWriter: SecurityErrorWriter,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val rawPartUpload = request.requestURI.startsWith(PART_UPLOAD_PREFIX)
        if (!rawPartUpload && request.contentLengthLong > maxBytes) {
            errorWriter.write(response, 413, "PAYLOAD_TOO_LARGE", "The request body is too large")
            return
        }
        filterChain.doFilter(request, response)
    }

    companion object {
        const val PART_UPLOAD_PREFIX = "/api/v1/uploads/"
    }
}
