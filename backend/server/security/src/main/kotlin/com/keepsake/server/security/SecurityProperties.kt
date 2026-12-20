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
    val jwtKeyId: String = "1",
    val previousJwtSecrets: String = "",
    val issuer: String = "keepsake-server",
    val audience: String = "keepsake-api",
    val accessTokenTtl: Duration = Duration.ofMinutes(15),
    val refreshTokenTtl: Duration = Duration.ofDays(30),
    val allowedOrigins: List<String> = emptyList(),
    val maxAuthAttemptsPerMinute: Int = 10,
    val maxApiRequestsPerMinute: Int = 300,
    val maxJsonRequestBytes: Long = 1048576,
    val passwordResetOutbox: String = "",
) {
    fun requireValidSecret() {
        require(jwtSecret.toByteArray().size >= 32) {
            "keepsake.security.jwt-secret must be at least 32 bytes and is not set"
        }
    }

    fun jwtKeys(): List<Pair<String, String>> {
        requireValidSecret()
        require(jwtKeyId.isNotBlank()) { "keepsake.security.jwt-key-id must not be blank" }
        val previous = previousJwtSecrets.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { entry ->
            val id = entry.substringBefore(':', "").trim()
            val secret = entry.substringAfter(':', "").trim()
            require(id.isNotEmpty() && secret.toByteArray().size >= 32) {
                "Each previous JWT secret needs an id and at least 32 bytes"
            }
            require(id != jwtKeyId) { "The previous JWT key id must differ from the primary key id" }
            id to secret
        }
        require(previous.map { it.first }.distinct().size == previous.size) { "Duplicate previous JWT key id" }
        return listOf(jwtKeyId to jwtSecret) + previous
    }
}
