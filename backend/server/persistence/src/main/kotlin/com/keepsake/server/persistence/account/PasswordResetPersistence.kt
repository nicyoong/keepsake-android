package com.keepsake.server.persistence.account

import com.keepsake.server.domain.account.PasswordResetToken
import com.keepsake.server.domain.account.PasswordResetTokenRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Entity
@Table(name = "password_reset_tokens")
class PasswordResetTokenJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    @Column(name = "token_hash", nullable = false, length = 64) var tokenHash: String = "",
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.EPOCH,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "used_at") var usedAt: Instant? = null,
)

interface PasswordResetTokenJpaRepository : JpaRepository<PasswordResetTokenJpaEntity, UUID> {
    fun findByTokenHash(tokenHash: String): PasswordResetTokenJpaEntity?

    @Modifying
    @Query("update PasswordResetTokenJpaEntity t set t.usedAt = :at where t.id = :id and t.usedAt is null")
    fun consume(@Param("id") id: UUID, @Param("at") at: Instant): Int

    @Modifying
    @Query("update PasswordResetTokenJpaEntity t set t.usedAt = :at where t.userId = :userId and t.usedAt is null")
    fun revokeAll(@Param("userId") userId: UUID, @Param("at") at: Instant): Int
}

@Component
class JpaPasswordResetTokenRepository(private val rows: PasswordResetTokenJpaRepository) : PasswordResetTokenRepository {

    override fun save(token: PasswordResetToken): PasswordResetToken = rows.save(token.toEntity()).toDomain()

    override fun findByHash(tokenHash: String): PasswordResetToken? =
        rows.findByTokenHash(tokenHash)?.toDomain()

    @Transactional
    override fun consume(id: UUID, at: Instant): Boolean = rows.consume(id, at) == 1

    @Transactional
    override fun revokeAllForUser(userId: UUID, at: Instant) { rows.revokeAll(userId, at) }
}

private fun PasswordResetTokenJpaEntity.toDomain() = PasswordResetToken(id, userId, tokenHash, expiresAt, createdAt, usedAt)

private fun PasswordResetToken.toEntity() = PasswordResetTokenJpaEntity(id, userId, tokenHash, expiresAt, createdAt, usedAt)
