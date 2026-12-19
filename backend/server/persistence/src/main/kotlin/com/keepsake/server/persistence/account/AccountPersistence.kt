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
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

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
    @Column(name = "session_id") var sessionId: UUID? = null,
)

interface UserJpaRepository : JpaRepository<UserJpaEntity, UUID> {
    fun findByNormalizedEmail(normalizedEmail: String): UserJpaEntity?
}

interface RefreshTokenJpaRepository : JpaRepository<RefreshTokenJpaEntity, UUID> {
    fun findByTokenHash(tokenHash: String): RefreshTokenJpaEntity?

    fun findAllByUserIdAndRevokedAtIsNull(userId: UUID): List<RefreshTokenJpaEntity>

    fun findAllBySessionIdAndRevokedAtIsNull(sessionId: UUID): List<RefreshTokenJpaEntity>

    @Modifying
    @Query("update RefreshTokenJpaEntity t set t.revokedAt = :at, t.replacedBy = :replacedBy where t.id = :id and t.revokedAt is null")
    fun consume(@Param("id") id: UUID, @Param("at") at: Instant, @Param("replacedBy") replacedBy: UUID): Int
}

@Component
class JpaUserRepository(private val rows: UserJpaRepository) : UserRepository {

    override fun findById(id: UUID): User? = rows.findById(id).orElse(null)?.toDomain()

    override fun findByNormalizedEmail(normalizedEmail: String): User? =
        rows.findByNormalizedEmail(normalizedEmail)?.toDomain()

    override fun save(user: User): User {
        return try {
            rows.saveAndFlush(user.toEntity()).toDomain()
        } catch (_: DataIntegrityViolationException) {
            throw ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists")
        }
    }
}

@Component
class JpaRefreshTokenRepository(private val rows: RefreshTokenJpaRepository) : RefreshTokenRepository {

    override fun save(token: RefreshToken): RefreshToken = rows.save(token.toEntity()).toDomain()

    override fun findByHash(tokenHash: String): RefreshToken? =
        rows.findByTokenHash(tokenHash)?.toDomain()

    override fun revoke(id: UUID, at: Instant, replacedBy: UUID?) {
        rows.findById(id).orElse(null)?.let { row ->
            row.revokedAt = row.revokedAt ?: at
            row.replacedBy = replacedBy
            rows.save(row)
        }
    }

    @Transactional
    override fun consume(id: UUID, at: Instant, replacedBy: UUID): Boolean =
        rows.consume(id, at, replacedBy) == 1

    override fun revokeSession(sessionId: UUID, at: Instant) {
        val rowsToRevoke = rows.findAllBySessionIdAndRevokedAtIsNull(sessionId)
        rowsToRevoke.forEach { it.revokedAt = at }
        rows.saveAll(rowsToRevoke)
    }

    override fun revokeAllForUser(userId: UUID, at: Instant) {
        val rowsToRevoke = rows.findAllByUserIdAndRevokedAtIsNull(userId)
        rowsToRevoke.forEach { it.revokedAt = at }
        rows.saveAll(rowsToRevoke)
    }
}

private fun UserJpaEntity.toDomain() = User(
    id = id,
    email = email,
    normalizedEmail = normalizedEmail,
    passwordHash = passwordHash,
    displayName = displayName,
    status = AccountStatus.valueOf(status),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deactivatedAt = deactivatedAt,
    version = version,
)

private fun User.toEntity() = UserJpaEntity(
    id = id,
    email = email,
    normalizedEmail = normalizedEmail,
    passwordHash = passwordHash,
    displayName = displayName,
    status = status.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deactivatedAt = deactivatedAt,
    version = version,
)

private fun RefreshTokenJpaEntity.toDomain() = RefreshToken(
    id = id,
    userId = userId,
    tokenHash = tokenHash,
    expiresAt = expiresAt,
    createdAt = createdAt,
    revokedAt = revokedAt,
    replacedBy = replacedBy,
    sessionId = sessionId,
)

private fun RefreshToken.toEntity() = RefreshTokenJpaEntity(
    id = id,
    userId = userId,
    tokenHash = tokenHash,
    expiresAt = expiresAt,
    createdAt = createdAt,
    revokedAt = revokedAt,
    replacedBy = replacedBy,
    sessionId = sessionId,
)
