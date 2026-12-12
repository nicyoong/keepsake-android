package com.keepsake.server.domain.account

import java.time.Instant
import java.util.UUID

/** Account lifecycle. A deactivated account keeps its data but cannot sign in. */
enum class AccountStatus { ACTIVE, DEACTIVATED }

/**
 * The server side account. [normalizedEmail] is the uniqueness key and is stored in
 * lower case; [email] keeps the form the user typed for display.
 */
data class User(
    val id: UUID,
    val email: String,
    val normalizedEmail: String,
    val passwordHash: String,
    val displayName: String,
    val status: AccountStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deactivatedAt: Instant? = null,
    val version: Long = 0,
) {
    val isActive: Boolean get() = status == AccountStatus.ACTIVE

    fun withoutSecrets(): User = copy(passwordHash = "")
}
