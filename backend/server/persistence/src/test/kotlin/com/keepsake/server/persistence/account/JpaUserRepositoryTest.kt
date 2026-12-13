package com.keepsake.server.persistence.account

import com.keepsake.server.common.ConflictException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.dao.DataIntegrityViolationException

class JpaUserRepositoryTest {
    private val rows = mockk<UserJpaRepository>()
    private val repository = JpaUserRepository(rows)
    private val id = UUID.randomUUID()
    private val row = UserJpaEntity(
        id = id,
        email = "Ada@Example.com",
        normalizedEmail = "ada@example.com",
        passwordHash = "hash",
        displayName = "Ada",
        status = AccountStatus.ACTIVE.name,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    @Test
    fun `findById maps the row to the domain`() {
        every { rows.findById(id) } returns Optional.of(row)
        val user = repository.findById(id)!!
        assertEquals("Ada@Example.com", user.email)
        assertEquals(AccountStatus.ACTIVE, user.status)
    }

    @Test
    fun `findById returns null when the row is absent`() {
        every { rows.findById(id) } returns Optional.empty()
        assertNull(repository.findById(id))
    }

    @Test
    fun `findByNormalizedEmail maps the row to the domain`() {
        every { rows.findByNormalizedEmail("ada@example.com") } returns row
        assertEquals(id, repository.findByNormalizedEmail("ada@example.com")!!.id)
    }

    @Test
    fun `save maps the domain to the row`() {
        every { rows.saveAndFlush(any()) } answers { firstArg() }
        val saved = repository.save(
            User(
                id = id,
                email = "Ada@Example.com",
                normalizedEmail = "ada@example.com",
                passwordHash = "hash",
                displayName = "Ada",
                status = AccountStatus.ACTIVE,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
        assertEquals("ada@example.com", saved.normalizedEmail)
    }

    @Test
    fun `save turns a duplicate email into a conflict`() {
        every { rows.saveAndFlush(any()) } throws DataIntegrityViolationException("duplicate")
        val error = assertThrows(ConflictException::class.java) {
            repository.save(
                User(
                    id = id,
                    email = "ada@example.com",
                    normalizedEmail = "ada@example.com",
                    passwordHash = "hash",
                    displayName = "Ada",
                    status = AccountStatus.ACTIVE,
                    createdAt = Instant.EPOCH,
                    updatedAt = Instant.EPOCH,
                ),
            )
        }
        assertEquals("EMAIL_ALREADY_REGISTERED", error.code)
    }
}
