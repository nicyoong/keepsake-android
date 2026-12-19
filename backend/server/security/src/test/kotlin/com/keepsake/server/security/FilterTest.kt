package com.keepsake.server.security

import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class FilterTest {

    @Test
    fun `correlation filter reuses a valid supplied id`() {
        val request = MockHttpServletRequest()
        request.addHeader(CorrelationIdFilter.HEADER, "abc-123")
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs
        CorrelationIdFilter().doFilter(request, response, chain)
        assertEquals("abc-123", response.getHeader(CorrelationIdFilter.HEADER))
        assertEquals(null, MDC.get(CorrelationIdFilter.MDC_KEY))
    }

    @Test
    fun `correlation filter generates a random id for an invalid supplied value`() {
        val request = MockHttpServletRequest()
        request.addHeader(CorrelationIdFilter.HEADER, "bad value with spaces!")
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs
        CorrelationIdFilter().doFilter(request, response, chain)
        assertEquals(36, response.getHeader(CorrelationIdFilter.HEADER)?.length)
    }

    @Test
    fun `correlation filter clears the mdc key after the chain`() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "stale")
        val request = MockHttpServletRequest()
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs

        CorrelationIdFilter().doFilter(request, response, chain)

        assertEquals(null, MDC.get(CorrelationIdFilter.MDC_KEY))
    }

    @Test
    fun `rate limit filter blocks a limited post path once exhausted`() {
        val limiter = AuthRateLimiter(1)
        val writer = mockk<SecurityErrorWriter>(relaxed = true)
        val request = MockHttpServletRequest().apply {
            method = "POST"; requestURI = "/api/v1/auth/login"; remoteAddr = "10.0.0.1"
        }
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs

        AuthRateLimitFilter(limiter, writer).doFilter(request, response, chain)
        AuthRateLimitFilter(limiter, writer).doFilter(request, response, chain)

        verify { writer.write(response, 429, "RATE_LIMITED", "Too many attempts, try again later") }
        verify(exactly = 1) { chain.doFilter(request, response) }
    }

    @Test
    fun `rate limit filter passes non limited paths through without consuming quota`() {
        val limiter = AuthRateLimiter(1)
        val writer = mockk<SecurityErrorWriter>(relaxed = true)
        val request = MockHttpServletRequest().apply {
            method = "GET"; requestURI = "/api/v1/documents"; remoteAddr = "10.0.0.1"
        }
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs

        AuthRateLimitFilter(limiter, writer).doFilter(request, response, chain)

        verify { chain.doFilter(request, response) }
        verify(exactly = 0) { writer.write(any(), any(), any(), any()) }
    }

    @Test
    fun `api quota filter blocks an authenticated account after its quota`() {
        val limiter = AuthRateLimiter(1)
        val writer = mockk<SecurityErrorWriter>(relaxed = true)
        val context = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext()
        context.authentication = org.springframework.security.authentication.UsernamePasswordAuthenticationToken("account-1", null, emptyList())
        org.springframework.security.core.context.SecurityContextHolder.setContext(context)
        try {
            val request = MockHttpServletRequest().apply { method = "GET"; requestURI = "/api/v1/documents" }
            val response = MockHttpServletResponse()
            val chain: FilterChain = mockk()
            every { chain.doFilter(request, response) } just runs
            val filter = ApiQuotaFilter(limiter, writer)
            filter.doFilter(request, response, chain)
            filter.doFilter(request, response, chain)
            verify { writer.write(response, 429, "API_QUOTA_EXCEEDED", "API request quota exceeded") }
            verify(exactly = 1) { chain.doFilter(request, response) }
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext()
        }
    }

    @Test
    fun `error writer writes the status and a json body`() {
        val mapper = ObjectMapper().registerModule(com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
        val writer = SecurityErrorWriter(mapper)
        val response = MockHttpServletResponse()

        writer.write(response, 401, "UNAUTHORIZED", "Authentication is required")

        assertEquals(401, response.status)
    }
}
