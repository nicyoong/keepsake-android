package com.keepsake.server.domain.account

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccountServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val user = User(
        id = UUID.randomUUID(),
        email = "Ada@Example.com",
        normalizedEmail = "ada@example.com",
        passwordHash = "hash",
        displayName = "Ada",
        status = AccountStatus.ACTIVE,
        createdAt = now,
        updatedAt = now,
    )

    private class FakeUsers(var stored: User?) : UserRepository {
        override fun findById(id: UUID): User? = stored?.takeIf { it.id == id }
        override fun findByNormalizedEmail(normalizedEmail: String): User? =
            stored?.takeIf { it.normalizedEmail == normalizedEmail }

        override fun save(user: User): User {
            stored = user
            return user
        }
    }

    private class FakeRefreshTokens : RefreshTokenRepository {
        val revokedUsers = mutableListOf<UUID>()
        override fun save(token: RefreshToken): RefreshToken = token
        override fun findByHash(tokenHash: String): RefreshToken? = null
        override fun revoke(id: UUID, at: Instant, replacedBy: UUID?) = Unit
        override fun consume(id: UUID, at: Instant, replacedBy: UUID) = false
        override fun revokeSession(sessionId: UUID, at: Instant) = Unit
        override fun revokeAllForUser(userId: UUID, at: Instant) {
            revokedUsers += userId
        }
    }

    @Test
    fun profileReturnsTheStoredAccount() {
        val service = AccountService(FakeUsers(user), FakeRefreshTokens())
        assertEquals("ada@example.com", service.profile(user.id).normalizedEmail)
    }

    @Test
    fun updateTrimsTheDisplayNameAndBumpsTheVersion() {
        val service = AccountService(FakeUsers(user), FakeRefreshTokens())
        val updated = service.updateProfile(user.id, "  Ada Lovelace  ", now)
        assertEquals("Ada Lovelace", updated.displayName)
        assertEquals(1, updated.version)
    }

    @Test
    fun blankDisplayNameIsRejected() {
        val service = AccountService(FakeUsers(user), FakeRefreshTokens())
        assertThrows(BadRequestException::class.java) { service.updateProfile(user.id, "   ", now) }
    }

    @Test
    fun deactivateIsIdempotentAndRevokesSessionsOnce() {
        val repo = FakeUsers(user)
        val tokens = FakeRefreshTokens()
        val service = AccountService(repo, tokens)
        val once = service.deactivate(user.id, now)
        val twice = service.deactivate(user.id, now.plusSeconds(60))
        assertTrue(!once.isActive)
        assertEquals(once.version, twice.version)
        assertEquals(AccountStatus.DEACTIVATED, repo.stored?.status)
        assertEquals(listOf(user.id), tokens.revokedUsers)
    }

    @Test
    fun unknownAccountIsNotFound() {
        val service = AccountService(FakeUsers(null), FakeRefreshTokens())
        assertThrows(NotFoundException::class.java) { service.profile(UUID.randomUUID()) }
    }
}
