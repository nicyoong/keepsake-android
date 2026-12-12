package com.keepsake.server.security

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedDeque

/**
 * A single node sliding window limiter for the authentication endpoints. It is a
 * coarse guard, not a distributed quota; a multi node deployment must move the state
 * to a shared store.
 */
class AuthRateLimiter(
    private val maxAttempts: Int,
    private val window: Duration = Duration.ofMinutes(1),
    private val clock: Clock = Clock.systemUTC(),
) {
    private val attempts = ConcurrentHashMap<String, ConcurrentLinkedDeque<Instant>>()

    fun tryAcquire(key: String): Boolean {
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
