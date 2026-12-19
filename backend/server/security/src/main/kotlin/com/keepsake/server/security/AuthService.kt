package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.UnauthorizedException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.AuthSession
import com.keepsake.server.domain.account.AuthSessionRepository
import com.keepsake.server.domain.account.RefreshToken
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.User
import com.keepsake.server.domain.account.UserRepository
import com.keepsake.server.domain.security.AuditOutcome
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.NoopAuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.util.Base64
import java.util.HexFormat
import java.util.Locale
import java.util.UUID
import org.slf4j.MDC
import org.springframework.security.crypto.password.PasswordEncoder

/** Optional client context. It labels a session and is never used as a credential. */
data class DeviceContext(
    val deviceId: String? = null,
    val deviceName: String = "",
    val clientVersion: String = "",
)

data class AuthResult(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshTokenExpiresAt: Instant,
    val user: User,
)

/**
 * Registration, login, rotation and revocation. Access tokens are JWTs with a short
 * life; refresh tokens are random opaque values stored only as a SHA-256 hash.
 */
class AuthService(
    private val users: UserRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val sessions: AuthSessionRepository,
    private val passwordEncoder: PasswordEncoder,
    private val tokenIssuer: TokenIssuer,
    private val properties: SecurityProperties,
    private val clock: Clock,
    private val audit: AuditTrail = NoopAuditTrail,
) {

    private val random = SecureRandom()

    fun register(
        email: String,
        password: String,
        displayName: String,
        device: DeviceContext = DeviceContext(),
    ): AuthResult {
        val cleanEmail = requireEmail(email)
        val cleanDevice = cleanDevice(device)
        val normalized = normalizeEmail(cleanEmail)
        val cleanName = displayName.trim()
        if (cleanName.length !in 1..120) {
            throw BadRequestException("VALIDATION_FAILED", "Display name must be 1 to 120 characters")
        }
        PasswordPolicy.validate(password)
        if (users.findByNormalizedEmail(normalized) != null) {
            throw ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists")
        }
        val now = Instant.now(clock)
        val user = users.save(
            User(
                id = UUID.randomUUID(),
                email = cleanEmail,
                normalizedEmail = normalized,
                passwordHash = passwordEncoder.encode(password),
                displayName = cleanName,
                status = AccountStatus.ACTIVE,
                createdAt = now,
                updatedAt = now,
            )
        )
        recordAudit("AUTH_REGISTERED", user.id, "ACCOUNT", user.id.toString())
        return issue(user, now, device = cleanDevice)
    }

    fun login(email: String, password: String, device: DeviceContext = DeviceContext()): AuthResult {
        val cleanDevice = cleanDevice(device)
        val normalized = normalizeEmail(email)
        val user = users.findByNormalizedEmail(normalized)
        val matches = user != null && passwordEncoder.matches(password, user.passwordHash)
        if (user == null || !matches || !user.isActive) {
            recordAudit("AUTH_LOGIN_FAILED", user?.id, "ACCOUNT", user?.id?.toString(), AuditOutcome.FAILURE)
            throw UnauthorizedException("AUTH_INVALID_CREDENTIALS", "Email or password is incorrect")
        }
        val result = issue(user, Instant.now(clock), device = cleanDevice)
        recordAudit("AUTH_LOGIN_SUCCEEDED", user.id, "ACCOUNT", user.id.toString())
        return result
    }

    fun refresh(rawToken: String): AuthResult {
        val now = Instant.now(clock)
        val stored = refreshTokens.findByHash(hash(rawToken)) ?: refreshRejected(null, null)
        if (stored.revokedAt != null) {
            stored.sessionId?.let { sessions.revoke(it, now); refreshTokens.revokeSession(it, now) }
            refreshRejected(stored.userId, stored.sessionId?.toString())
        }
        if (!stored.isUsable(now)) refreshRejected(stored.userId, stored.sessionId?.toString())
        val session = stored.sessionId?.let { sessions.findById(it) }?.takeIf { it.isActive(now) }
            ?: refreshRejected(stored.userId, stored.sessionId?.toString())
        val user = users.findById(stored.userId)?.takeIf { it.isActive }
            ?: refreshRejected(stored.userId, stored.sessionId?.toString())
        val result = issue(user, now, session)
        val replacement = refreshTokens.findByHash(hash(result.refreshToken))
        if (replacement == null || !refreshTokens.consume(stored.id, now, replacement.id)) {
            refreshTokens.revokeSession(session.id, now)
            sessions.revoke(session.id, now)
            refreshRejected(session.userId, session.id.toString())
        }
        sessions.touch(session.id, now)
        recordAudit("AUTH_REFRESHED", user.id, "AUTH_SESSION", session.id.toString())
        return result
    }
    fun logout(rawToken: String) {
        val now = Instant.now(clock)
        refreshTokens.findByHash(hash(rawToken))?.let {
            if (it.revokedAt == null) refreshTokens.revoke(it.id, now, null)
            it.sessionId?.let { sessionId -> sessions.revoke(sessionId, now) }
            recordAudit("AUTH_LOGOUT", it.userId, "AUTH_SESSION", it.sessionId?.toString())
        }
    }
    fun listSessions(userId: UUID): List<AuthSession> {
        val now = Instant.now(clock)
        recordAudit("SESSIONS_LISTED", userId, "ACCOUNT", userId.toString())
        return sessions.findAllByUserId(userId).filter { it.isActive(now) }.sortedByDescending { it.lastUsedAt }
    }
    fun revokeSession(userId: UUID, sessionId: UUID) {
        val now = Instant.now(clock)
        val session = sessions.findById(sessionId)?.takeIf { it.userId == userId }
            ?: throw NotFoundException("SESSION_NOT_FOUND", "Session not found")
        sessions.revoke(session.id, now)
        refreshTokens.revokeSession(session.id, now)
        recordAudit("SESSION_REVOKED", userId, "AUTH_SESSION", session.id.toString())
    }
    fun revokeAllSessions(userId: UUID) {
        val now = Instant.now(clock)
        sessions.findAllByUserId(userId).filter { it.revokedAt == null }.forEach {
            sessions.revoke(it.id, now)
            refreshTokens.revokeSession(it.id, now)
        }
        recordAudit("SESSIONS_REVOKED", userId, "ACCOUNT", userId.toString())
    }
    private fun refreshRejected(accountId: UUID?, sessionId: String?): Nothing {
        recordAudit("AUTH_REFRESH_REJECTED", accountId, "AUTH_SESSION", sessionId, AuditOutcome.DENIED)
        throw UnauthorizedException("AUTH_INVALID_REFRESH_TOKEN", "The refresh token is not valid")
    }
    private fun recordAudit(
        action: String,
        accountId: UUID?,
        resourceType: String,
        resourceId: String?,
        outcome: AuditOutcome = AuditOutcome.SUCCESS,
    ) {
        audit.record(
            SecurityAuditEvent(
                accountId = accountId, actorId = accountId, action = action, resourceType = resourceType,
                resourceId = resourceId, outcome = outcome, correlationId = MDC.get(CorrelationIdFilter.MDC_KEY),
            ),
        )
    }

    private fun issue(
        user: User,
        now: Instant,
        existing: AuthSession? = null,
        device: DeviceContext = DeviceContext(),
    ): AuthResult {
        val session = existing ?: sessions.save(
            AuthSession(
                id = UUID.randomUUID(),
                userId = user.id,
                deviceId = device.deviceId,
                deviceName = device.deviceName,
                clientVersion = device.clientVersion,
                createdAt = now,
                lastUsedAt = now,
                expiresAt = now.plus(properties.refreshTokenTtl),
            )
        )
        val access = tokenIssuer.issue(user, now, session.id)
        val rawRefresh = newRefreshToken()
        val expiresAt = session.expiresAt
        refreshTokens.save(
            RefreshToken(
                id = UUID.randomUUID(),
                userId = user.id,
                tokenHash = hash(rawRefresh),
                expiresAt = expiresAt,
                createdAt = now,
                sessionId = session.id,
            )
        )
        return AuthResult(
            accessToken = access.value,
            refreshToken = rawRefresh,
            accessTokenExpiresAt = access.expiresAt,
            refreshTokenExpiresAt = expiresAt,
            user = user,
        )
    }

    private fun cleanDevice(device: DeviceContext): DeviceContext {
        val id = device.deviceId?.trim()?.takeIf { it.isNotEmpty() }
        val name = device.deviceName.trim()
        val version = device.clientVersion.trim()
        if ((id?.length ?: 0) > 120 || name.length > 120 || version.length > 40) {
            throw BadRequestException("VALIDATION_FAILED", "Device details are too long")
        }
        return DeviceContext(id, name, version)
    }

    private fun newRefreshToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun requireEmail(email: String): String {
        val clean = email.trim()
        if (clean.length !in 3..320 || !clean.contains('@') || clean.startsWith('@') || clean.endsWith('@')) {
            throw BadRequestException("VALIDATION_FAILED", "A valid email address is required")
        }
        return clean
    }

    companion object {
        fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.ROOT)

        fun hash(value: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
            return HexFormat.of().formatHex(digest)
        }
    }
}

/** A small, explicit password policy. It is checked before any hashing work. */
object PasswordPolicy {
    fun validate(password: String) {
        if (password.length < 12) {
            throw BadRequestException("WEAK_PASSWORD", "Password must be at least 12 characters")
        }
        if (password.length > 128) {
            throw BadRequestException("WEAK_PASSWORD", "Password must be at most 128 characters")
        }
        if (!password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            throw BadRequestException("WEAK_PASSWORD", "Password must contain a letter and a digit")
        }
    }
}
