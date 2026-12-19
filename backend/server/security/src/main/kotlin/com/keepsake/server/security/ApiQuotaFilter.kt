package com.keepsake.server.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

/** Applies a per account request quota to every authenticated API call. */
class ApiQuotaFilter(
    private val limiter: RateLimiter,
    private val errorWriter: SecurityErrorWriter,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication != null && authentication.isAuthenticated) {
            val key = "api:${authentication.name}"
            if (!limiter.tryAcquire(key)) {
                response.setHeader("Retry-After", "60")
                errorWriter.write(response, 429, "API_QUOTA_EXCEEDED", "API request quota exceeded")
                return
            }
        }
        filterChain.doFilter(request, response)
    }
}
