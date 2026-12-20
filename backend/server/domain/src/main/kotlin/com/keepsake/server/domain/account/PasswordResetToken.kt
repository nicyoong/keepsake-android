package com.keepsake.server.domain.account

import java.time.Instant
import java.util.UUID

/** A one time password reset token. Only [tokenHash] is stored. */
data class PasswordResetToken(
    val id: UUID,
    val userId: UUID,
    val tokenHash: String,
    val expiresAt: Instant,
    val createdAt: Instant,
    val usedAt: Instant? = null,
) {
    fun isUsable(at: Instant): Boolean = usedAt == null && expiresAt.isAfter(at)
}

interface PasswordResetTokenRepository {
    fun save(token: PasswordResetToken): PasswordResetToken

    fun findByHash(tokenHash: String): PasswordResetToken?

    /** Atomically marks an unused token as used. Returns false on a lost race. */
    fun consume(id: UUID, at: Instant): Boolean

    /** Marks every unused token of the account as used. */
    fun revokeAllForUser(userId: UUID, at: Instant)
}
