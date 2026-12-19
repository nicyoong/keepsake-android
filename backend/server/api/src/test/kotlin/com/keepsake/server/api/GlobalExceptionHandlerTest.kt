package com.keepsake.server.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun badRequestDoesNotEchoTheExceptionMessage() {
        val detail = handler.handleBadRequest().detail.toString()
        assertEquals("The request is not valid", detail)
        assertFalse(detail.contains("secret"))
    }

    @Test
    fun genericFailureDoesNotEchoTheExceptionMessage() {
        val detail = handler.handleGeneric().detail.toString()
        assertEquals("An unexpected error occurred", detail)
    }
}
