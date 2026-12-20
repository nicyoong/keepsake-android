package com.keepsake.server.persistence.account

import com.keepsake.server.domain.account.PasswordResetToken
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class JpaPasswordResetTokenRepositoryTest {
    private val rows = mockk<PasswordResetTokenJpaRepository>()
    private val repository = JpaPasswordResetTokenRepository(rows)
    private val id = UUID.randomUUID()
    private val user = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")

    private fun row() = PasswordResetTokenJpaEntity(id, user, "hash", now.plusSeconds(60), now)

    @Test
    fun `save and find map the token`() {
        every { rows.save(any()) } answers { firstArg() }
        every { rows.findByTokenHash("hash") } returns row()
        assertEquals("hash", repository.save(PasswordResetToken(id, user, "hash", now.plusSeconds(60), now)).tokenHash)
        assertEquals(id, repository.findByHash("hash")!!.id)
    }

    @Test
    fun `consume is true only when one row changes`() {
        every { rows.consume(id, now) } returns 1 andThen 0
        assertTrue(repository.consume(id, now))
        assertFalse(repository.consume(id, now))
    }

    @Test
    fun `revokeAllForUser marks every unused token`() {
        every { rows.revokeAll(user, now) } returns 2
        repository.revokeAllForUser(user, now)
        verify { rows.revokeAll(user, now) }
    }
}
