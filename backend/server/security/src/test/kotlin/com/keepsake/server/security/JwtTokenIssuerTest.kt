package com.keepsake.server.security

import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtValidationException
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder

class JwtTokenIssuerTest {

    private val secret = "a-development-secret-that-is-at-least-32-bytes"
    private val key = SecretKeySpec(secret.toByteArray(), "HmacSHA256")
    private val encoder = SecurityConfig().jwtEncoder(SecurityProperties(jwtSecret = secret))
    private val decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
    private val now: Instant = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val user = User(
        id = UUID.randomUUID(),
        email = "ada@example.com",
        normalizedEmail = "ada@example.com",
        passwordHash = "hash",
        displayName = "Ada",
        status = AccountStatus.ACTIVE,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun issuedTokenCarriesTheSubjectEmailAndExpiry() {
        val properties = SecurityProperties(jwtSecret = secret, accessTokenTtl = Duration.ofMinutes(15))
        val token = JwtTokenIssuer(encoder, properties, clock).issue(user, now)
        val decoded = decoder.decode(token.value)
        assertEquals(user.id.toString(), decoded.subject)
        assertEquals("ada@example.com", decoded.getClaimAsString("email"))
        assertEquals(now.plus(Duration.ofMinutes(15)), decoded.expiresAt)
        assertEquals("keepsake-server", decoded.getClaimAsString("iss"))
        assertEquals(listOf("keepsake-api"), decoded.audience)
        assertEquals("1", decoded.headers["kid"])
    }

    @Test
    fun aRotatedJwtKeyStillAcceptsTokensFromThePreviousKey() {
        val oldToken = JwtTokenIssuer(encoder, SecurityProperties(jwtSecret = secret, jwtKeyId = "1"), clock).issue(user, now)
        val newSecret = "a-new-development-secret-that-is-at-least-32-bytes"
        val rotated = SecurityProperties(jwtSecret = newSecret, jwtKeyId = "2", previousJwtSecrets = "1:$secret")
        assertEquals(user.id.toString(), SecurityConfig().jwtDecoder(rotated).decode(oldToken.value).subject)
        val withoutPrevious = SecurityProperties(jwtSecret = newSecret, jwtKeyId = "2")
        assertThrows(org.springframework.security.oauth2.jwt.JwtException::class.java) {
            SecurityConfig().jwtDecoder(withoutPrevious).decode(oldToken.value)
        }
    }

    @Test
    fun malformedPreviousJwtSecretsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            SecurityProperties(jwtSecret = secret, previousJwtSecrets = "bad").jwtKeys()
        }
        assertThrows(IllegalArgumentException::class.java) {
            SecurityProperties(jwtSecret = secret, previousJwtSecrets = "1:$secret").jwtKeys()
        }
    }

    @Test
    fun decoderRejectsATokenWithAnotherAudience() {
        val properties = SecurityProperties(jwtSecret = secret)
        val other = properties.copy(audience = "another-service")
        val token = JwtTokenIssuer(encoder, other, clock).issue(user, now)
        val decoder = SecurityConfig().jwtDecoder(properties)
        assertThrows(JwtValidationException::class.java) { decoder.decode(token.value) }
        assertEquals(user.id.toString(), decoder.decode(JwtTokenIssuer(encoder, properties, clock).issue(user, now).value).subject)
    }

    @Test
    fun issuedTokenCarriesTheSessionIdWhenProvided() {
        val sessionId = UUID.randomUUID()
        val token = JwtTokenIssuer(encoder, SecurityProperties(jwtSecret = secret), clock).issue(user, now, sessionId)
        assertEquals(sessionId.toString(), decoder.decode(token.value).getClaimAsString("sid"))
    }

    @Test
    fun expiredTokenIsRejectedByTheDecoder() {
        val properties = SecurityProperties(jwtSecret = secret, accessTokenTtl = Duration.ofMinutes(5))
        val issuedAt = now.minus(Duration.ofHours(1))
        val token = JwtTokenIssuer(encoder, properties, clock).issue(user, issuedAt)
        assertThrows(JwtValidationException::class.java) { decoder.decode(token.value) }
    }

    @Test
    fun aShortSecretFailsFast() {
        val properties = SecurityProperties(jwtSecret = "too-short")
        assertThrows(IllegalArgumentException::class.java) { properties.requireValidSecret() }
    }
}
