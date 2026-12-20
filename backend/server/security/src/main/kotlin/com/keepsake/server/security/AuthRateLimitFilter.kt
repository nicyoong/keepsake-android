package com.keepsake.server.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

/** Applies the configured limiter to the endpoints that accept credentials. */
class AuthRateLimitFilter(
    private val limiter: RateLimiter,
    private val errorWriter: SecurityErrorWriter,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        if (request.method == "POST" && request.requestURI in LIMITED_PATHS) {
            val key = "${request.remoteAddr}:${request.requestURI}"
            if (!limiter.tryAcquire(key)) {
                response.setHeader("Retry-After", "60")
                errorWriter.write(response, 429, "RATE_LIMITED", "Too many attempts, try again later")
                return
            }
        }
        filterChain.doFilter(request, response)
    }

    companion object {
        val LIMITED_PATHS = setOf(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/password-reset/request",
            "/api/v1/auth/password-reset/confirm",
        )
    }
}
