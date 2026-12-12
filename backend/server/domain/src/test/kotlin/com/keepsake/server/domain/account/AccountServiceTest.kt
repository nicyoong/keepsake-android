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

