package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PasswordPolicyTest {

    @Test
    fun `a long password with a letter and a digit passes`() {
        PasswordPolicy.validate("keepsake2026")
    }

    @Test
    fun `a short password is rejected`() {
        val error = assertThrows(BadRequestException::class.java) {
            PasswordPolicy.validate("short123456")
        }
        assertEquals("WEAK_PASSWORD", error.code)
    }

    @Test
    fun `a password over 128 characters is rejected`() {
        val error = assertThrows(BadRequestException::class.java) {
            PasswordPolicy.validate("a1" + "x".repeat(127))
        }
        assertEquals(400, error.status)
    }

    @Test
    fun `a password without a digit or a letter is rejected`() {
        assertThrows(BadRequestException::class.java) {
            PasswordPolicy.validate("onlylettershere")
        }
        assertThrows(BadRequestException::class.java) {
            PasswordPolicy.validate("123456789012")
        }
    }
}
