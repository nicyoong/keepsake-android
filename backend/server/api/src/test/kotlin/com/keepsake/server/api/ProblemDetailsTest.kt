package com.keepsake.server.api

import com.keepsake.server.common.ApiError
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class ProblemDetailsTest {

    @Test
    fun badRequestProducesProblemDetail() {
        val pd = ProblemDetails.of(ApiError("BAD_REQUEST", "bad", 400))
        assertNotNull(pd)
    }

    @Test
    fun internalProducesProblemDetail() {
        val pd = ProblemDetails.of(ApiError("INTERNAL", "oops", 500))
        assertNotNull(pd)
    }
}
