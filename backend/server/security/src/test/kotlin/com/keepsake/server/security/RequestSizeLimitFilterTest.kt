package com.keepsake.server.security

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class RequestSizeLimitFilterTest {

    private val writer = mockk<SecurityErrorWriter>(relaxed = true)

    private fun request(uri: String, length: Int): MockHttpServletRequest =
        MockHttpServletRequest().apply {
            method = "POST"
            requestURI = uri
            setContent(ByteArray(length))
        }

    @Test
    fun `an oversized json request is rejected before the chain`() {
        val filter = RequestSizeLimitFilter(16, writer)
        val request = request("/api/v1/documents", 17)
        val response = MockHttpServletResponse()
        val chain: FilterChain = mockk()
        every { chain.doFilter(request, response) } just runs

        filter.doFilter(request, response, chain)

        verify { writer.write(response, 413, "PAYLOAD_TOO_LARGE", "The request body is too large") }
        verify(exactly = 0) { chain.doFilter(request, response) }
    }

    @Test
    fun `a small json request and a raw upload part pass through`() {
        val filter = RequestSizeLimitFilter(16, writer)
        val small = request("/api/v1/documents", 16)
        val upload = request("/api/v1/uploads/123/parts", 1024)
        val chain: FilterChain = mockk(relaxed = true)

        filter.doFilter(small, MockHttpServletResponse(), chain)
        filter.doFilter(upload, MockHttpServletResponse(), chain)

        verify(exactly = 2) { chain.doFilter(any(), any()) }
        verify(exactly = 0) { writer.write(any(), any(), any(), any()) }
    }
}
