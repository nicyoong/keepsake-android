package com.keepsake.server.persistence.account

import com.keepsake.server.common.ConflictException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.RefreshToken
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.User
import com.keepsake.server.domain.account.UserRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "users")
class UserJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(nullable = false) var email: String = "",
    @Column(name = "normalized_email", nullable = false) var normalizedEmail: String = "",
    @Column(name = "password_hash", nullable = false) var passwordHash: String = "",
    @Column(name = "display_name", nullable = false) var displayName: String = "",
    @Column(nullable = false) var status: String = AccountStatus.ACTIVE.name,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "deactivated_at") var deactivatedAt: Instant? = null,
    @Column(nullable = false) var version: Long = 0,
)

@Entity
@Table(name = "refresh_tokens")
class RefreshTokenJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    @Column(name = "token_hash", nullable = false, length = 64) var tokenHash: String = "",
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.EPOCH,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "revoked_at") var revokedAt: Instant? = null,
    @Column(name = "replaced_by") var replacedBy: UUID? = null,
)

