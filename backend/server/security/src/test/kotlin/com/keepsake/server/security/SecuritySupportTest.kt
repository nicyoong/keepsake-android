package com.keepsake.server.security

import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder

class SecuritySupportTest {
    private val secret = "0123456789abcdef0123456789abcdef"
    private val key = SecretKeySpec(secret.toByteArray(), "HmacSHA256")
    private val encoder = SecurityConfig().jwtEncoder(SecurityProperties(jwtSecret = secret))
    private val decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
    private val now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val user = User(
        UUID.randomUUID(), "ada@example.com", "ada@example.com", "hash", "Ada",
        AccountStatus.ACTIVE, now, now, null, 1,
    )

    @Test
    fun `jwt issuer carries the account claims and the configured expiry`() {
        val token = JwtTokenIssuer(encoder, SecurityProperties(secret, accessTokenTtl = Duration.ofMinutes(15)), clock)
            .issue(user, now)
        val decoded = decoder.decode(token.value)

        assertEquals(user.id.toString(), decoded.subject)
        assertEquals("ada@example.com", decoded.getClaimAsString("email"))
        assertEquals("keepsake-server", decoded.getClaimAsString("iss"))
        assertEquals(now.plus(Duration.ofMinutes(15)), decoded.expiresAt)
        assertEquals(now.plus(Duration.ofMinutes(15)), token.expiresAt)
    }

    @Test
    fun `rate limiter enforces the sliding window per key`() {
        val limiter = AuthRateLimiter(2, Duration.ofMinutes(1), clock)

        assertTrue(limiter.tryAcquire("a"))
        assertTrue(limiter.tryAcquire("a"))
        assertFalse(limiter.tryAcquire("a"))
        assertTrue(limiter.tryAcquire("b"))

        limiter.clear()
        assertTrue(limiter.tryAcquire("a"))
    }

    @Test
    fun `security properties require at least thirty two bytes of secret`() {
        SecurityProperties(secret).requireValidSecret()
        assertThrows(IllegalArgumentException::class.java) { SecurityProperties("short").requireValidSecret() }
    }
}
