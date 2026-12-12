package com.keepsake.server.domain.account

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID

/** Reads and changes the authenticated user's own profile. Ownership comes from the caller. */
class AccountService(
    private val users: UserRepository,
    private val refreshTokens: RefreshTokenRepository,
) {

    fun profile(userId: UUID): User = requireUser(userId)

    fun updateProfile(userId: UUID, displayName: String, now: Instant = Instant.now()): User {
        val user = requireUser(userId)
        val clean = displayName.trim()
        if (clean.length !in 1..120) {
            throw BadRequestException("VALIDATION_FAILED", "Display name must be 1 to 120 characters")
        }
        return users.save(user.copy(displayName = clean, updatedAt = now, version = user.version + 1))
    }

    fun deactivate(userId: UUID, now: Instant = Instant.now()): User {
        val user = requireUser(userId)
        if (!user.isActive) return user
        refreshTokens.revokeAllForUser(userId, now)
        return users.save(
            user.copy(
                status = AccountStatus.DEACTIVATED,
                deactivatedAt = now,
                updatedAt = now,
                version = user.version + 1,
            )
        )
    }

    private fun requireUser(userId: UUID): User =
        users.findById(userId) ?: throw NotFoundException("ACCOUNT_NOT_FOUND", "Account not found")
}
