package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.domain.account.AuthSessionRepository
import com.keepsake.server.domain.account.PasswordResetToken
import com.keepsake.server.domain.account.PasswordResetTokenRepository
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.UserRepository
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID
import org.slf4j.MDC
import org.springframework.security.crypto.password.PasswordEncoder

/** One time password reset with generic responses and full session revocation. */
class PasswordResetService(
    private val users: UserRepository,
    private val tokens: PasswordResetTokenRepository,
    private val sessions: AuthSessionRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
    private val notifier: PasswordResetNotifier,
    private val audit: AuditTrail = NoopAuditTrail,
) {
    private val random = SecureRandom()

    fun request(email: String) {
        val user = users.findByNormalizedEmail(AuthService.normalizeEmail(email))?.takeIf { it.isActive } ?: return
        val now = Instant.now(clock)
        val raw = newToken()
        val expiresAt = now.plus(RESET_TOKEN_TTL)
        tokens.save(PasswordResetToken(UUID.randomUUID(), user.id, AuthService.hash(raw), expiresAt, now))
        notifier.send(user.email, raw, expiresAt)
        recordAudit("AUTH_PASSWORD_RESET_REQUESTED", user.id)
    }

    fun reset(rawToken: String, newPassword: String) {
        PasswordPolicy.validate(newPassword)
        val now = Instant.now(clock)
        val stored = tokens.findByHash(AuthService.hash(rawToken))?.takeIf { it.isUsable(now) }
        val user = stored?.let { users.findById(it.userId) }?.takeIf { it.isActive }
        if (stored == null || user == null || !tokens.consume(stored.id, now)) {
            throw BadRequestException("AUTH_INVALID_RESET_TOKEN", "The reset token is not valid")
        }
        users.save(user.copy(passwordHash = passwordEncoder.encode(newPassword), updatedAt = now))
        tokens.revokeAllForUser(user.id, now)
        sessions.revokeAllForUser(user.id, now)
        refreshTokens.revokeAllForUser(user.id, now)
        recordAudit("AUTH_PASSWORD_RESET", user.id)
    }

    private fun newToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun recordAudit(action: String, accountId: UUID) {
        audit.record(
            SecurityAuditEvent(
                accountId = accountId, actorId = accountId, action = action, resourceType = "ACCOUNT",
                resourceId = accountId.toString(), correlationId = MDC.get(CorrelationIdFilter.MDC_KEY),
            ),
        )
    }

    companion object {
        val RESET_TOKEN_TTL: Duration = Duration.ofMinutes(30)
    }
}
