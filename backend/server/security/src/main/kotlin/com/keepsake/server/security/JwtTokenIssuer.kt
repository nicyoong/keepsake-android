package com.keepsake.server.security

import com.keepsake.server.domain.account.User
import java.time.Clock
import java.time.Instant
import java.util.UUID
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters

/** The signed access token and the instant it stops being valid. */
data class AccessToken(val value: String, val expiresAt: Instant)

interface TokenIssuer {
    fun issue(user: User, now: Instant, sessionId: UUID? = null): AccessToken
}

/** Issues short lived HS256 access tokens. Refresh tokens are opaque and not JWTs. */
class JwtTokenIssuer(
    private val encoder: JwtEncoder,
    private val properties: SecurityProperties,
    private val clock: Clock,
) : TokenIssuer {

    override fun issue(user: User, now: Instant, sessionId: UUID?): AccessToken {
        val issuedAt = now.atZone(clock.zone).toInstant()
        val expiresAt = issuedAt.plus(properties.accessTokenTtl)
        val claims = JwtClaimsSet.builder()
            .issuer(properties.issuer)
            .subject(user.id.toString())
            .audience(listOf(properties.audience))
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .claim("email", user.email)
            .claim("scope", "account")
            .apply { if (sessionId != null) claim("sid", sessionId.toString()) }
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).keyId(properties.jwtKeyId).build()
        val token = encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return AccessToken(token, expiresAt)
    }
}
