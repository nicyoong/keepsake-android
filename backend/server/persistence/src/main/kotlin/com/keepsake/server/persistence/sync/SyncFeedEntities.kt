package com.keepsake.server.persistence.sync

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant
import java.util.UUID
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

data class ProcessedOperationId(
    val accountId: UUID = UUID.randomUUID(),
    val operationId: String = "",
) : Serializable

@Entity
@IdClass(ProcessedOperationId::class)
@Table(name = "processed_operations")
class ProcessedOperationJpaEntity(
    @Id @Column(name = "account_id") var accountId: UUID = UUID.randomUUID(),
    @Id @Column(name = "operation_id") var operationId: String = "",
    @Column(nullable = false, columnDefinition = "text") var outcome: String = "{}",
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
)

interface ProcessedOperationJpaRepository : JpaRepository<ProcessedOperationJpaEntity, ProcessedOperationId>

@Entity
@Table(name = "change_log")
class ChangeLogJpaEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var sequence: Long = 0,
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "resource_type", nullable = false) var resourceType: String = "",
    @Column(name = "resource_id", nullable = false) var resourceId: UUID = UUID.randomUUID(),
    @Column(name = "resource_version", nullable = false) var resourceVersion: Long = 0,
    @Column(name = "change_type", nullable = false) var changeType: String = "",
    @Column(name = "changed_at", nullable = false) var changedAt: Instant = Instant.EPOCH,
    @Column(nullable = false) var deleted: Boolean = false,
    @Column(nullable = false, columnDefinition = "text") var payload: String = "{}",
)

interface ChangeLogJpaRepository : JpaRepository<ChangeLogJpaEntity, Long> {
    fun findByOwnerIdAndSequenceGreaterThanOrderBySequenceAsc(
        ownerId: UUID,
        sequence: Long,
        pageable: Pageable,
    ): List<ChangeLogJpaEntity>

    @Query("select coalesce(max(c.sequence), 0) from ChangeLogJpaEntity c where c.ownerId = :ownerId")
    fun latestSequence(ownerId: UUID): Long
}
