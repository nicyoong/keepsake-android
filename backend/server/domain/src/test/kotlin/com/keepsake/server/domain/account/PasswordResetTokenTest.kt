package com.keepsake.server.domain.account

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PasswordResetTokenTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun token(expiresAt: Instant = now.plusSeconds(60), usedAt: Instant? = null) =
        PasswordResetToken(UUID.randomUUID(), UUID.randomUUID(), "hash", expiresAt, now, usedAt)

    @Test
    fun aTokenIsUsableOnlyOnceAndBeforeExpiry() {
        assertTrue(token().isUsable(now))
        assertFalse(token(expiresAt = now).isUsable(now))
        assertFalse(token(usedAt = now).isUsable(now))
    }
}
