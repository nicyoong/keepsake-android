package com.keepsake.server.security

import com.keepsake.server.domain.account.*
import io.mockk.*
import jakarta.servlet.FilterChain
import java.time.*
import java.util.UUID
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.mock.web.*
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken

class SessionGuardFilterTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val userId = UUID.randomUUID()
    private val sessionId = UUID.randomUUID()
    private val sessions = mockk<AuthSessionRepository>()
    private val users = mockk<UserRepository>(relaxed = true)
    private val writer = mockk<SecurityErrorWriter>(relaxed = true)
    private val chain = mockk<FilterChain>(relaxed = true)
    private val filter = SessionGuardFilter(sessions, users, writer, Clock.fixed(now, ZoneOffset.UTC))
    @AfterEach fun clear() = SecurityContextHolder.clearContext()
    private fun signIn() {
        val jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(userId.toString()).claim("sid", sessionId.toString()).issuedAt(now).expiresAt(now.plusSeconds(300)).build()
        SecurityContextHolder.getContext().authentication = JwtAuthenticationToken(jwt)
    }
    private fun session(revoked: Boolean = false) = AuthSession(sessionId, userId, createdAt = now, lastUsedAt = now, expiresAt = now.plusSeconds(300), revokedAt = if (revoked) now else null)
    private fun user(status: AccountStatus = AccountStatus.ACTIVE) = User(userId, "a@example.com", "a@example.com", "hash", "A", status, now, now)
    @Test fun `an active session passes through`() {
        signIn(); every { sessions.findById(sessionId) } returns session(); every { users.findById(userId) } returns user()
        filter.doFilter(MockHttpServletRequest(), MockHttpServletResponse(), chain)
        verify { chain.doFilter(any(), any()) }; verify(exactly = 0) { writer.write(any(), any(), any(), any()) }
    }
    @Test fun `a revoked session or deactivated account is rejected`() {
        signIn(); every { sessions.findById(sessionId) } returns session(revoked = true); every { users.findById(userId) } returns user()
        val response = MockHttpServletResponse()
        filter.doFilter(MockHttpServletRequest(), response, chain)
        signIn(); every { sessions.findById(sessionId) } returns session(); every { users.findById(userId) } returns user(AccountStatus.DEACTIVATED)
        filter.doFilter(MockHttpServletRequest(), response, chain)
        verify(exactly = 2) { writer.write(response, 401, "UNAUTHORIZED", "The session is no longer valid") }
        verify(exactly = 0) { chain.doFilter(any(), any()) }
    }
}
