package com.keepsake.app

import com.keepsake.core.common.Result
import com.keepsake.core.common.Ulid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM startup checks. The Hilt component graph itself is verified by the
 * build: KSP generates the components and hiltJavaCompileDebug fails the build
 * if any binding is missing. These tests exercise the framework-free core types
 * that the application is built from.
 */
class KeepsakeApplicationTest {
    @Test
    fun ulidProducesUnique26CharIdentifiers() {
        val a = Ulid.new()
        val b = Ulid.new()
        assertEquals(26, a.length)
        assertTrue(a != b)
    }

    @Test
    fun resultSuccessHoldsValue() {
        val r = Result.of { 7 }
        assertTrue(r.isSuccess)
        assertEquals(7, r.getOrDefault(-1))
    }

    @Test
    fun resultFailureCarriesError() {
        val r = Result.of<Nothing> { throw IllegalStateException("boom") }
        assertTrue(r is Result.Failure)
    }
}
