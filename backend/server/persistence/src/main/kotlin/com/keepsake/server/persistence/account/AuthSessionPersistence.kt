package com.keepsake.server.persistence.account

import com.keepsake.server.domain.account.AuthSession
import com.keepsake.server.domain.account.AuthSessionRepository
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Component

/** JDBC storage for auth sessions. Updates never cross the owning user boundary. */
@Component
class JdbcAuthSessionRepository(private val jdbc: JdbcTemplate) : AuthSessionRepository {
    override fun save(session: AuthSession): AuthSession {
        jdbc.update(
            "INSERT INTO auth_sessions (id, user_id, device_id, device_name, client_version, created_at, last_used_at, expires_at, revoked_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (id) DO UPDATE SET device_id = EXCLUDED.device_id, device_name = EXCLUDED.device_name, client_version = EXCLUDED.client_version, last_used_at = EXCLUDED.last_used_at, expires_at = EXCLUDED.expires_at, revoked_at = EXCLUDED.revoked_at",
            session.id, session.userId, session.deviceId, session.deviceName, session.clientVersion,
            ts(session.createdAt), ts(session.lastUsedAt), ts(session.expiresAt), session.revokedAt?.let(::ts),
        )
        return session
    }
    override fun findById(id: UUID): AuthSession? =
        jdbc.query("SELECT * FROM auth_sessions WHERE id = ?", mapper, id).firstOrNull()
    override fun findAllByUserId(userId: UUID): List<AuthSession> =
        jdbc.query("SELECT * FROM auth_sessions WHERE user_id = ? ORDER BY created_at, id", mapper, userId)
    override fun revoke(id: UUID, at: Instant) {
        jdbc.update("UPDATE auth_sessions SET revoked_at = COALESCE(revoked_at, ?) WHERE id = ?", ts(at), id)
    }
    override fun revokeAllForUser(userId: UUID, at: Instant) {
        jdbc.update("UPDATE auth_sessions SET revoked_at = COALESCE(revoked_at, ?) WHERE user_id = ? AND revoked_at IS NULL", ts(at), userId)
    }
    override fun touch(id: UUID, at: Instant) {
        jdbc.update("UPDATE auth_sessions SET last_used_at = ? WHERE id = ?", ts(at), id)
    }
    private fun ts(value: Instant): Timestamp = Timestamp.from(value)
    private companion object {
        val mapper = RowMapper<AuthSession> { rs, _ ->
            AuthSession(
                id = rs.getObject("id", UUID::class.java), userId = rs.getObject("user_id", UUID::class.java),
                deviceId = rs.getString("device_id"), deviceName = rs.getString("device_name"),
                clientVersion = rs.getString("client_version"), createdAt = rs.getTimestamp("created_at").toInstant(),
                lastUsedAt = rs.getTimestamp("last_used_at").toInstant(), expiresAt = rs.getTimestamp("expires_at").toInstant(),
                revokedAt = rs.getTimestamp("revoked_at")?.toInstant(),
            )
        }
    }
}
