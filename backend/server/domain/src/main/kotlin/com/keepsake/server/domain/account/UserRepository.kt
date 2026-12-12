package com.keepsake.server.domain.account

import java.util.UUID

/** Persistence seam for accounts. Every read returns the row as stored. */
interface UserRepository {
    fun findById(id: UUID): User?

    fun findByNormalizedEmail(normalizedEmail: String): User?

    fun save(user: User): User
}
