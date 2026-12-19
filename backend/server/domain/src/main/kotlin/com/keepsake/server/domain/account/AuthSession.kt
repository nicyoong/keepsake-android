package com.keepsake.server.domain.account

import java.time.Instant
import java.util.UUID

/** A signed in session. The access token carries its id as the sid claim. */
data class AuthSession(
    val id: UUID, val userId: UUID, val deviceId: String? = null, val deviceName: String = "",
    val clientVersion: String = "", val createdAt: Instant, val lastUsedAt: Instant,
    val expiresAt: Instant, val revokedAt: Instant? = null,
) {
    fun isActive(at: Instant): Boolean = revokedAt == null && expiresAt.isAfter(at)
}

interface AuthSessionRepository {
    fun save(session: AuthSession): AuthSession
    fun findById(id: UUID): AuthSession?
    fun findAllByUserId(userId: UUID): List<AuthSession>
    fun revoke(id: UUID, at: Instant)
    fun revokeAllForUser(userId: UUID, at: Instant)
    fun touch(id: UUID, at: Instant)
}
