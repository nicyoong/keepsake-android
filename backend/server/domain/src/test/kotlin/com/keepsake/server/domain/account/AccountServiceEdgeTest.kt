package com.keepsake.server.domain.account

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccountServiceEdgeTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private class FakeUsers(var stored: User?) : UserRepository {
        override fun findById(id: UUID): User? = stored?.takeIf { it.id == id }
        override fun findByNormalizedEmail(normalizedEmail: String): User? = null
        override fun save(user: User): User { stored = user; return user }
    }

    private class FakeTokens : RefreshTokenRepository {
        var revoked = false
        override fun save(token: RefreshToken) = token
        override fun findByHash(tokenHash: String) = null
        override fun revoke(id: UUID, at: Instant, replacedBy: UUID?) {}
        override fun consume(id: UUID, at: Instant, replacedBy: UUID) = false
        override fun revokeSession(sessionId: UUID, at: Instant) {}
        override fun revokeAllForUser(userId: UUID, at: Instant) { revoked = true }
    }

    private fun user() = User(
        id = UUID.randomUUID(),
        email = "a@b.com",
        normalizedEmail = "a@b.com",
        passwordHash = "hash",
        displayName = "A",
        status = AccountStatus.ACTIVE,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `a display name above the limit is rejected`() {
        val u = user()
        val service = AccountService(FakeUsers(u), FakeTokens())
        assertThrows(BadRequestException::class.java) {
            service.updateProfile(u.id, "x".repeat(121), now)
        }
    }

    @Test
    fun `update bumps the version and writes the trimmed name`() {
        val original = user()
        val repo = FakeUsers(original)
        val service = AccountService(repo, FakeTokens())
        val updated = service.updateProfile(original.id, "  New  ", now)
        assertEquals("New", updated.displayName)
        assertEquals(original.version + 1, updated.version)
    }

    @Test
    fun `deactivate a deactivated account is a no-op that keeps the version`() {
        val stored = user().copy(status = AccountStatus.DEACTIVATED, deactivatedAt = now)
        val repo = FakeUsers(stored)
        val service = AccountService(repo, FakeTokens())
        val result = service.deactivate(stored.id, now)
        assertEquals(stored.version, result.version)
    }

    @Test
    fun `deactivate revokes the sessions and sets the timestamp`() {
        val stored = user()
        val repo = FakeUsers(stored)
        val tokens = FakeTokens()
        val service = AccountService(repo, tokens)
        val result = service.deactivate(stored.id, now.plusSeconds(1))
        assertTrue(tokens.revoked)
        assertEquals(now.plusSeconds(1), result.deactivatedAt)
    }

    @Test
    fun `profile for an unknown account is not found`() {
        val service = AccountService(FakeUsers(null), FakeTokens())
        assertThrows(NotFoundException::class.java) { service.profile(UUID.randomUUID()) }
    }
}
