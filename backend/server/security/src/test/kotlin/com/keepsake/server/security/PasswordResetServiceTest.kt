package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.domain.account.*
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.security.SecurityAuditEvent
import io.mockk.*
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class PasswordResetServiceTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val users = mockk<UserRepository>()
    private val tokens = mockk<PasswordResetTokenRepository>()
    private val sessions = mockk<AuthSessionRepository>(relaxed = true)
    private val refresh = mockk<RefreshTokenRepository>(relaxed = true)
    private val encoder = BCryptPasswordEncoder(4)
    private val notifier = mockk<PasswordResetNotifier>(relaxed = true)
    private val audit = mockk<AuditTrail>(relaxed = true)
    private val service = PasswordResetService(users, tokens, sessions, refresh, encoder, clock, notifier, audit)
    private val user = User(UUID.randomUUID(), "Ada@Example.com", "ada@example.com", "old-hash", "Ada", AccountStatus.ACTIVE, now, now)

    @Test
    fun requestStoresAHashAndSendsTheRawTokenOnlyToTheNotifier() {
        val saved = slot<PasswordResetToken>()
        val sent = slot<String>()
        every { users.findByNormalizedEmail("ada@example.com") } returns user
        every { tokens.save(capture(saved)) } answers { firstArg() }
        service.request(" ADA@example.com ")
        verify { notifier.send("Ada@Example.com", capture(sent), now.plus(PasswordResetService.RESET_TOKEN_TTL)) }
        assertEquals(AuthService.hash(sent.captured), saved.captured.tokenHash)
        assertTrue(saved.captured.tokenHash != sent.captured)
        verify { audit.record(match<SecurityAuditEvent> { it.action == "AUTH_PASSWORD_RESET_REQUESTED" }) }
    }

    @Test
    fun unknownEmailIsSilentAndSendsNothing() {
        every { users.findByNormalizedEmail("none@example.com") } returns null
        service.request("none@example.com")
        verify(exactly = 0) { tokens.save(any()) }
        verify(exactly = 0) { notifier.send(any(), any(), any()) }
    }

    @Test
    fun resetChangesThePasswordAndRevokesEverySessionAndToken() {
        val stored = PasswordResetToken(UUID.randomUUID(), user.id, AuthService.hash("token"), now.plusSeconds(60), now)
        every { tokens.findByHash(AuthService.hash("token")) } returns stored
        every { users.findById(user.id) } returns user
        every { tokens.consume(stored.id, now) } returns true
        every { tokens.revokeAllForUser(user.id, now) } just Runs
        val updated = slot<User>()
        every { users.save(capture(updated)) } answers { firstArg() }
        service.reset("token", "new password 123")
        assertTrue(encoder.matches("new password 123", updated.captured.passwordHash))
        verify { tokens.revokeAllForUser(user.id, now) }
        verify { sessions.revokeAllForUser(user.id, now) }
        verify { refresh.revokeAllForUser(user.id, now) }
        verify { audit.record(match<SecurityAuditEvent> { it.action == "AUTH_PASSWORD_RESET" }) }
    }

    @Test
    fun aUsedExpiredOrLostRaceTokenIsRejectedWithoutAChange() {
        every { tokens.findByHash(AuthService.hash("missing")) } returns null
        assertThrows(BadRequestException::class.java) { service.reset("missing", "new password 123") }
        val stored = PasswordResetToken(UUID.randomUUID(), user.id, AuthService.hash("token"), now.plusSeconds(60), now)
        every { tokens.findByHash(AuthService.hash("token")) } returns stored
        every { users.findById(user.id) } returns user
        every { tokens.consume(stored.id, now) } returns false
        assertThrows(BadRequestException::class.java) { service.reset("token", "new password 123") }
        verify(exactly = 0) { users.save(any()) }
    }
}
