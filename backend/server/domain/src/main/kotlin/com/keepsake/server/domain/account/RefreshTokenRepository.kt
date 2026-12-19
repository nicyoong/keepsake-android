package com.keepsake.server.domain.account

import java.time.Instant
import java.util.UUID

/**
 * A refresh token is stored only as a SHA-256 hash. [replacedBy] records the rotation
 * chain so a replayed token can be traced to its revoked predecessor.
 */
data class RefreshToken(
    val id: UUID,
    val userId: UUID,
    val tokenHash: String,
    val expiresAt: Instant,
    val createdAt: Instant,
    val revokedAt: Instant? = null,
    val replacedBy: UUID? = null,
    val sessionId: UUID? = null,
) {
    fun isUsable(at: Instant): Boolean = revokedAt == null && expiresAt.isAfter(at)
}

interface RefreshTokenRepository {
    fun save(token: RefreshToken): RefreshToken

    fun findByHash(tokenHash: String): RefreshToken?

    fun revoke(id: UUID, at: Instant, replacedBy: UUID?)

    /** Atomically revokes an unrevoked token. Returns false when another caller won the race. */
    fun consume(id: UUID, at: Instant, replacedBy: UUID): Boolean

    fun revokeSession(sessionId: UUID, at: Instant)

    fun revokeAllForUser(userId: UUID, at: Instant)
}
