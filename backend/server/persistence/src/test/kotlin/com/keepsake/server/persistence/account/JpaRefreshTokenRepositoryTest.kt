package com.keepsake.server.persistence.account

import com.keepsake.server.domain.account.RefreshToken
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaRefreshTokenRepositoryTest {
    private val rows = mockk<RefreshTokenJpaRepository>()
    private val repository = JpaRefreshTokenRepository(rows)
    private val id = UUID.randomUUID()
    private val user = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")

    private fun row(revokedAt: Instant? = null) = RefreshTokenJpaEntity(
        id = id,
        userId = user,
        tokenHash = "hash",
        expiresAt = now.plusSeconds(3600),
        createdAt = now,
        revokedAt = revokedAt,
    )

    @Test
    fun `save maps the domain to the row`() {
        every { rows.save(any()) } answers { firstArg() }
        val saved = repository.save(
            RefreshToken(id, user, "hash", now.plusSeconds(60), now),
        )
        assertEquals("hash", saved.tokenHash)
    }

    @Test
    fun `findByHash maps the row and returns null when absent`() {
        every { rows.findByTokenHash("hash") } returns row()
        every { rows.findByTokenHash("missing") } returns null
        assertEquals(id, repository.findByHash("hash")!!.id)
        assertNull(repository.findByHash("missing"))
    }

    @Test
    fun `revoke sets the first revocation time`() {
        val row = row()
        every { rows.findById(id) } returns Optional.of(row)
        every { rows.save(row) } returns row
        repository.revoke(id, now, UUID.randomUUID())
        assertEquals(now, row.revokedAt)
    }

    @Test
    fun `revoke keeps the original revocation time`() {
        val first = now.minusSeconds(60)
        val row = row(first)
        every { rows.findById(id) } returns Optional.of(row)
        every { rows.save(row) } returns row
        repository.revoke(id, now, null)
        assertEquals(first, row.revokedAt)
        assertNull(row.replacedBy)
    }

    @Test
    fun `revoke ignores a missing token`() {
        every { rows.findById(id) } returns Optional.empty()
        repository.revoke(id, now, null)
        verify(exactly = 0) { rows.save(any()) }
    }

    @Test
    fun `revokeAllForUser revokes every active token`() {
        val first = row()
        val second = RefreshTokenJpaEntity(id = UUID.randomUUID(), userId = user)
        every { rows.findAllByUserIdAndRevokedAtIsNull(user) } returns listOf(first, second)
        every { rows.saveAll(any<List<RefreshTokenJpaEntity>>()) } answers { firstArg() }
        repository.revokeAllForUser(user, now)
        assertEquals(now, first.revokedAt)
        assertEquals(now, second.revokedAt)
    }
}
