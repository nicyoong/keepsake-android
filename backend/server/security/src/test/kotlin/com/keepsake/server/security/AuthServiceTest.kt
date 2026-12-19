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
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class AuthServiceTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: java.time.ZoneId?): Clock = this
        override fun instant(): Instant = now
    }

    private class FakeUsers : UserRepository {
        val rows = linkedMapOf<UUID, User>()
        override fun findById(id: UUID): User? = rows[id]
        override fun findByNormalizedEmail(normalizedEmail: String): User? =
            rows.values.firstOrNull { it.normalizedEmail == normalizedEmail }

        override fun save(user: User): User {
            if (rows.values.any { it.normalizedEmail == user.normalizedEmail && it.id != user.id }) {
                throw ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists")
            }
            rows[user.id] = user
            return user
        }
    }

    private class FakeRefreshTokens : RefreshTokenRepository {
        val rows = linkedMapOf<UUID, RefreshToken>()
        var failNextConsume = false
        override fun save(token: RefreshToken): RefreshToken {
            rows[token.id] = token
            return token
        }

        override fun findByHash(tokenHash: String): RefreshToken? = rows.values.firstOrNull { it.tokenHash == tokenHash }

        override fun revoke(id: UUID, at: Instant, replacedBy: UUID?) {
            rows[id]?.let { rows[id] = it.copy(revokedAt = it.revokedAt ?: at, replacedBy = replacedBy) }
        }

        override fun consume(id: UUID, at: Instant, replacedBy: UUID): Boolean {
            val row = rows[id] ?: return false
            if (failNextConsume) { failNextConsume = false; return false }
            if (row.revokedAt != null) return false
            rows[id] = row.copy(revokedAt = at, replacedBy = replacedBy)
            return true
        }

        override fun revokeSession(sessionId: UUID, at: Instant) {
            rows.values.filter { it.sessionId == sessionId && it.revokedAt == null }
                .forEach { rows[it.id] = it.copy(revokedAt = at) }
        }

        override fun revokeAllForUser(userId: UUID, at: Instant) {
            rows.values.filter { it.userId == userId && it.revokedAt == null }
                .forEach { rows[it.id] = it.copy(revokedAt = at) }
        }
    }

    private class FakeSessions : AuthSessionRepository {
        val rows = linkedMapOf<UUID, AuthSession>()
        override fun save(session: AuthSession): AuthSession { rows[session.id] = session; return session }
        override fun findById(id: UUID): AuthSession? = rows[id]
        override fun findAllByUserId(userId: UUID): List<AuthSession> = rows.values.filter { it.userId == userId }
        override fun revoke(id: UUID, at: Instant) { rows[id]?.let { rows[id] = it.copy(revokedAt = it.revokedAt ?: at) } }
        override fun revokeAllForUser(userId: UUID, at: Instant) {
            rows.values.filter { it.userId == userId && it.revokedAt == null }.forEach { rows[it.id] = it.copy(revokedAt = at) }
        }
        override fun touch(id: UUID, at: Instant) { rows[id]?.let { rows[id] = it.copy(lastUsedAt = at) } }
    }

    private class FakeIssuer : TokenIssuer {
        var counter = 0
        var lastSessionId: UUID? = null
        override fun issue(user: User, now: Instant, sessionId: UUID?): AccessToken {
            counter++
            lastSessionId = sessionId
            return AccessToken("access-${user.id}-$counter", now.plus(Duration.ofMinutes(15)))
        }
    }

    private class FakeAudit : com.keepsake.server.domain.security.AuditTrail {
        val events = mutableListOf<com.keepsake.server.domain.security.SecurityAuditEvent>()
        override fun record(event: com.keepsake.server.domain.security.SecurityAuditEvent) { events += event }
    }

    private val clock = MutableClock(Instant.parse("2026-01-01T10:00:00Z"))
    private val audited = FakeAudit()
    private val users = FakeUsers()
    private val refreshTokens = FakeRefreshTokens()
    private val sessions = FakeSessions()
    private val issuer = FakeIssuer()
    private val encoder = BCryptPasswordEncoder(4)
    private val properties = SecurityProperties(
        jwtSecret = "test-secret-that-is-long-enough-for-hs256",
        refreshTokenTtl = Duration.ofDays(30),
    )
    private val service = AuthService(users, refreshTokens, sessions, encoder, issuer, properties, clock, audited)

    @Test
    fun registerStoresANormalizedEmailAndAHashedPassword() {
        val result = service.register("  Ada@Example.com ", "correct horse 42", "Ada")
        assertEquals("ada@example.com", result.user.normalizedEmail)
        assertNotEquals("correct horse 42", result.user.passwordHash)
        assertTrue(encoder.matches("correct horse 42", result.user.passwordHash))
        assertTrue(result.refreshToken.isNotBlank())
        assertEquals(64, AuthService.hash(result.refreshToken).length)
    }

    @Test
    fun duplicateEmailIsRejectedRegardlessOfCase() {
        service.register("ada@example.com", "correct horse 42", "Ada")
        assertThrows(ConflictException::class.java) {
            service.register("ADA@EXAMPLE.COM", "correct horse 42", "Ada")
        }
    }

    @Test
    fun weakPasswordAndBadEmailAreRejected() {
        assertThrows(BadRequestException::class.java) { service.register("ada@example.com", "short1", "Ada") }
        assertThrows(BadRequestException::class.java) { service.register("ada@example.com", "onlyletters", "Ada") }
        assertThrows(BadRequestException::class.java) { service.register("not-an-email", "correct horse 42", "Ada") }
    }

    @Test
    fun loginUsesOneGenericFailureMessage() {
        service.register("ada@example.com", "correct horse 42", "Ada")
        val wrongPassword = assertThrows(UnauthorizedException::class.java) {
            service.login("ada@example.com", "wrong password 1")
        }
        val unknownEmail = assertThrows(UnauthorizedException::class.java) {
            service.login("nobody@example.com", "wrong password 1")
        }
        assertEquals(wrongPassword.message, unknownEmail.message)
        assertEquals("AUTH_INVALID_CREDENTIALS", wrongPassword.code)
    }

    @Test
    fun deactivatedAccountCannotLogin() {
        val result = service.register("ada@example.com", "correct horse 42", "Ada")
        users.rows[result.user.id] = result.user.copy(status = AccountStatus.DEACTIVATED)
        assertThrows(UnauthorizedException::class.java) {
            service.login("ada@example.com", "correct horse 42")
        }
    }

    @Test
    fun refreshRotatesAndRevokesTheOldToken() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        val second = service.refresh(first.refreshToken)
        assertNotEquals(first.refreshToken, second.refreshToken)
        val old = refreshTokens.findByHash(AuthService.hash(first.refreshToken))
        assertTrue(old?.revokedAt != null)
        assertEquals(second.user.id, service.refresh(second.refreshToken).user.id)
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
    }

    @Test
    fun expiredRefreshTokenIsRejected() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        clock.now = clock.now.plus(Duration.ofDays(31))
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
    }

    @Test
    fun loginOutcomesAndRefreshRejectionAreAuditedWithoutSecrets() {
        service.register("ada@example.com", "correct horse 42", "Ada")
        assertThrows(UnauthorizedException::class.java) { service.login("ada@example.com", "wrong password 1") }
        service.login("ada@example.com", "correct horse 42")
        val login = audited.events.filter { it.action.startsWith("AUTH_LOGIN") }.map { it.action }
        assertEquals(listOf("AUTH_LOGIN_FAILED", "AUTH_LOGIN_SUCCEEDED"), login)
        assertThrows(UnauthorizedException::class.java) { service.refresh("not-a-token") }
        val rejected = audited.events.single { it.action == "AUTH_REFRESH_REJECTED" }
        assertEquals(com.keepsake.server.domain.security.AuditOutcome.DENIED, rejected.outcome)
        assertTrue(audited.events.none { it.toString().contains("correct horse 42") || it.toString().contains("not-a-token") })
    }

    @Test
    fun eachLoginCreatesASessionBoundToItsTokenAndAccessToken() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        val session = sessions.rows.values.single()
        assertEquals(first.user.id, session.userId)
        assertEquals(session.id, refreshTokens.findByHash(AuthService.hash(first.refreshToken))?.sessionId)
        assertEquals(session.id, issuer.lastSessionId)
    }

    @Test
    fun loginStoresDeviceContextOnTheSession() {
        service.register("ada@example.com", "correct horse 42", "Ada", DeviceContext("device-1", " Pixel ", "2.0"))
        val session = sessions.rows.values.single()
        assertEquals("device-1", session.deviceId)
        assertEquals("Pixel", session.deviceName)
        assertEquals("2.0", session.clientVersion)
        assertThrows(BadRequestException::class.java) {
            service.login("ada@example.com", "correct horse 42", DeviceContext(deviceName = "x".repeat(121)))
        }
    }

    @Test
    fun sessionsAreListedAndRevokedForTheirOwnerOnly() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        val other = service.register("bob@example.com", "correct horse 42", "Bob")
        val session = sessions.rows.values.first { it.userId == first.user.id }
        assertEquals(listOf(session.id), service.listSessions(first.user.id).map { it.id })
        assertThrows(NotFoundException::class.java) { service.revokeSession(other.user.id, session.id) }
        service.revokeSession(first.user.id, session.id)
        assertFalse(sessions.rows[session.id]!!.isActive(clock.now))
        assertTrue(service.listSessions(first.user.id).isEmpty())
        service.revokeAllSessions(other.user.id)
        assertTrue(service.listSessions(other.user.id).isEmpty())
        assertEquals(2, audited.events.count { it.action == "SESSIONS_LISTED" && it.accountId == first.user.id })
        assertTrue(audited.events.any { it.action == "SESSIONS_LISTED" && it.accountId == other.user.id })
    }

    @Test
    fun aRevokedSessionCannotRefreshAndLogoutRevokesIt() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        service.logout(first.refreshToken)
        assertFalse(sessions.rows.values.single().isActive(clock.now))
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
    }

    @Test
    fun replayOfARotatedTokenRevokesTheWholeSession() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        val second = service.refresh(first.refreshToken)
        val session = sessions.rows.values.single()
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
        assertFalse(session.isActive(clock.now) && sessions.rows[session.id]!!.isActive(clock.now))
        assertThrows(UnauthorizedException::class.java) { service.refresh(second.refreshToken) }
    }

    @Test
    fun aLostRotationRaceRevokesTheSession() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        refreshTokens.failNextConsume = true
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
        assertFalse(sessions.rows.values.single().isActive(clock.now))
    }

    @Test
    fun logoutRevokesTheRefreshToken() {
        val first = service.register("ada@example.com", "correct horse 42", "Ada")
        service.logout(first.refreshToken)
        val stored = refreshTokens.findByHash(AuthService.hash(first.refreshToken))
        assertFalse(stored!!.isUsable(clock.now))
        assertThrows(UnauthorizedException::class.java) { service.refresh(first.refreshToken) }
    }
}
