package com.keepsake.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultTest {
    @Test
    fun successHoldsValue() {
        val r = com.keepsake.core.common.Result.of { 42 }
        assertTrue(r is com.keepsake.core.common.Result.Success)
        assertEquals(42, (r as com.keepsake.core.common.Result.Success).value)
    }

    @Test
    fun failureHoldsError() {
        val r = com.keepsake.core.common.Result.of<Nothing> { throw IllegalStateException("x") }
        assertTrue(r is com.keepsake.core.common.Result.Failure)
    }
}
