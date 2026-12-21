package com.keepsake.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResultTest {

    @Test
    fun `success carries the value and maps it`() {
        val result = Result.Success(2)

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull())
        assertEquals(2, result.getOrDefault(0))
        assertEquals(Result.Success(4), result.map { it * 2 })
    }

    @Test
    fun `failure keeps the error and maps to itself`() {
        val error = IllegalStateException("boom")
        val result: Result<Int> = Result.of { throw error }

        assertFalse(result.isSuccess)
        assertNull(result.getOrNull())
        assertEquals(7, result.getOrDefault(7))
        val mapped = result.map { it.toString() }
        assertTrue(mapped is Result.Failure)
        assertSame(error, (mapped as Result.Failure).error)
    }

    @Test
    fun `of wraps a thrown error as failure`() {
        val ok = Result.of { "value" }
        val failed = Result.of<String> { error("no value") }

        assertEquals(Result.Success("value"), ok)
        assertTrue(failed is Result.Failure)
        assertEquals("no value", (failed as Result.Failure).error.message)
    }
}
