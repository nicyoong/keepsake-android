package com.keepsake.server.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CommonModelTest {

    @Test
    fun `page result advances only while items remain`() {
        val first = PageResult(listOf("a", "b"), page = 0, size = 2, total = 5)
        val last = first.copy(page = 2, items = listOf("e"))
        val exact = first.copy(page = 1, size = 3, total = 3)

        assertTrue(first.hasNext)
        assertFalse(last.hasNext)
        assertFalse(exact.hasNext)
    }

    @Test
    fun `page result rejects invalid page and size`() {
        assertThrows(IllegalArgumentException::class.java) {
            PageResult(emptyList<String>(), page = -1, size = 10, total = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageResult(emptyList<String>(), page = 0, size = 0, total = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PageResult(emptyList<String>(), page = 0, size = 101, total = 0)
        }
    }

    @Test
    fun `each domain exception maps to its status`() {
        val cases = listOf(
            BadRequestException("A", "m") to 400,
            UnauthorizedException("A", "m") to 401,
            ForbiddenException("A", "m") to 403,
            NotFoundException("A", "m") to 404,
            ConflictException("A", "m") to 409,
            RateLimitedException("A", "m") to 429,
            ServiceUnavailableException("A", "m") to 503,
        )
        cases.forEach { (error, status) ->
            assertEquals(status, error.status)
            assertEquals("A", error.code)
            assertEquals("m", error.message)
        }
    }

    @Test
    fun `error response defaults carry no field errors or correlation id`() {
        val error = ErrorResponse(code = "NOT_FOUND", message = "Missing", status = 404)

        assertEquals(emptyList<FieldErrorDetail>(), error.fieldErrors)
        assertNull(error.correlationId)
        assertNotNull(error.timestamp)
        val apiError = ApiError("CODE", "detail", 400)
        assertEquals(400, apiError.status)
    }
}
