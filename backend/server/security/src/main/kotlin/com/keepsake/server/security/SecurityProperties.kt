package com.keepsake.server.security

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Security settings come from the environment. The secret is never committed for a
 * real deployment; the local profile supplies a development placeholder only.
 */
@ConfigurationProperties("keepsake.security")
data class SecurityProperties(
    val jwtSecret: String = "",
    val issuer: String = "keepsake-server",
    val audience: String = "keepsake-api",
    val accessTokenTtl: Duration = Duration.ofMinutes(15),
    val refreshTokenTtl: Duration = Duration.ofDays(30),
    val allowedOrigins: List<String> = emptyList(),
    val maxAuthAttemptsPerMinute: Int = 10,
    val maxJsonRequestBytes: Long = 1048576,
) {
    fun requireValidSecret() {
        require(jwtSecret.toByteArray().size >= 32) {
            "keepsake.security.jwt-secret must be at least 32 bytes and is not set"
        }
    }
}
