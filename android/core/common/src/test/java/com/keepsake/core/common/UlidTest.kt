package com.keepsake.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UlidTest {

    @Test
    fun `new returns 26 Crockford base32 characters`() {
        val id = Ulid.new()

        assertEquals(26, id.length)
        assertTrue(id.all { it in "0123456789ABCDEFGHJKMNPQRSTVWXYZ" })
    }

    @Test
    fun `two generated identifiers differ`() {
        assertNotEquals(Ulid.new(), Ulid.new())
    }

    @Test
    fun `now is the same as new`() {
        assertEquals(26, Ulid.now().length)
    }
}
