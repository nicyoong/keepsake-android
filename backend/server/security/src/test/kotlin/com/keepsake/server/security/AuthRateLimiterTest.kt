package com.keepsake.server.security

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthRateLimiterTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = now
    }

    @Test
    fun attemptsAboveTheLimitAreRefusedUntilTheWindowMoves() {
        val clock = MutableClock(Instant.parse("2026-01-01T10:00:00Z"))
        val limiter = AuthRateLimiter(maxAttempts = 3, window = Duration.ofMinutes(1), clock = clock)
        assertTrue(limiter.tryAcquire("ip"))
        assertTrue(limiter.tryAcquire("ip"))
        assertTrue(limiter.tryAcquire("ip"))
        assertFalse(limiter.tryAcquire("ip"))
        assertTrue(limiter.tryAcquire("other-ip"))
        clock.now = clock.now.plus(Duration.ofSeconds(61))
        assertTrue(limiter.tryAcquire("ip"))
    }

    @Test
    fun thePasswordEncoderIsArgon2() {
        val encoder = SecurityConfig().passwordEncoder()
        assertTrue(encoder is org.springframework.security.crypto.argon2.Argon2PasswordEncoder)
    }
}
