package com.keepsake.server.security

import java.sql.Timestamp
import java.time.Clock
import java.time.Duration
import java.time.Instant
import org.springframework.jdbc.core.JdbcTemplate

/** Fixed window limiter backed by PostgreSQL, so all server nodes share one counter. */
class JdbcRateLimiter(
    private val jdbc: JdbcTemplate,
    private val maxAttempts: Int,
    private val window: Duration = Duration.ofMinutes(1),
    private val clock: Clock = Clock.systemUTC(),
) : RateLimiter {
    override fun tryAcquire(key: String): Boolean {
        val now = Instant.now(clock)
        val size = window.toMillis()
        val windowStart = Instant.ofEpochMilli((now.toEpochMilli() / size) * size)
        jdbc.update(
            "DELETE FROM auth_rate_limit WHERE bucket = ? AND window_start < ?",
            key, Timestamp.from(windowStart.minus(window)),
        )
        val count = runCatching {
            jdbc.queryForObject(
                "INSERT INTO auth_rate_limit (bucket, window_start, counter) VALUES (?, ?, 1) " +
                    "ON CONFLICT (bucket, window_start) DO UPDATE SET counter = auth_rate_limit.counter + 1 " +
                    "WHERE auth_rate_limit.counter < ? RETURNING counter",
                Int::class.java, key, Timestamp.from(windowStart), maxAttempts,
            )
        }.getOrNull()
        return count != null
    }
}
