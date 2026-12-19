package com.keepsake.server.security

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedDeque

/** Shared limiter contract used by authentication rate limit filters. */
interface RateLimiter {
    fun tryAcquire(key: String): Boolean
}

/** Single node sliding window limiter kept for local and unit test use. */
class AuthRateLimiter(
    private val maxAttempts: Int,
    private val window: Duration = Duration.ofMinutes(1),
    private val clock: Clock = Clock.systemUTC(),
) : RateLimiter {
    private val attempts = ConcurrentHashMap<String, ConcurrentLinkedDeque<Instant>>()

    override fun tryAcquire(key: String): Boolean {
        val now = Instant.now(clock)
        val cutoff = now.minus(window)
        val recent = attempts.computeIfAbsent(key) { ConcurrentLinkedDeque() }
        synchronized(recent) {
            while (recent.peekFirst()?.isBefore(cutoff) == true) recent.pollFirst()
            if (recent.size >= maxAttempts) return false
            recent.addLast(now)
            return true
        }
    }

    fun clear() = attempts.clear()
}
