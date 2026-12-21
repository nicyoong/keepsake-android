package com.keepsake.server.security

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.sql.Timestamp
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.JdbcTemplate

class JdbcRateLimiterTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = now
    }

    @Test
    fun `an accepted increment returns true and older windows are cleaned first`() {
        val jdbc = mockk<JdbcTemplate>()
        val cutoff = slot<Timestamp>()
        val bucket = slot<String>()
        every { jdbc.update(any<String>(), capture(bucket), capture(cutoff)) } returns 1
        every {
            jdbc.queryForObject(any<String>(), Int::class.java, any(), any<Timestamp>(), any<Int>())
        } returns 1
        val clock = MutableClock(Instant.parse("2026-01-01T10:00:30Z"))
        val limiter = JdbcRateLimiter(jdbc, maxAttempts = 5, window = Duration.ofMinutes(1), clock = clock)

        assertTrue(limiter.tryAcquire("ip:login"))
        assertEquals("ip:login", bucket.captured)
        assertEquals(Timestamp.from(Instant.parse("2026-01-01T09:59:00Z")), cutoff.captured)
    }

    @Test
    fun `a refused increment returns false`() {
        val jdbc = mockk<JdbcTemplate>()
        every { jdbc.update(any<String>(), any(), any<Timestamp>()) } returns 0
        every {
            jdbc.queryForObject(any<String>(), Int::class.java, any(), any<Timestamp>(), any<Int>())
        } throws org.springframework.dao.EmptyResultDataAccessException(1)
        val limiter = JdbcRateLimiter(jdbc, maxAttempts = 1, window = Duration.ofMinutes(1))

        assertFalse(limiter.tryAcquire("ip:login"))
    }
}
