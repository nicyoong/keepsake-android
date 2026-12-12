package com.keepsake.server.persistence.events

import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.EventRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "events")
class EventJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "owner_id", nullable = false) var ownerId: UUID = UUID.randomUUID(),
    @Column(name = "document_id") var documentId: UUID? = null,
    @Column(nullable = false) var title: String = "",
    @Column var description: String? = null,
    @Column(nullable = false) var category: String = EventCategory.CUSTOM.name,
    @Column(name = "event_date") var eventDate: LocalDate? = null,
    @Column(name = "start_at") var startAt: Instant? = null,
    @Column(name = "end_at") var endAt: Instant? = null,
    @Column var timezone: String? = null,
    @Column(name = "all_day", nullable = false) var allDay: Boolean = true,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.EPOCH,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.EPOCH,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
    @Column(nullable = false) var version: Long = 0,
)

interface EventJpaRepository : JpaRepository<EventJpaEntity, UUID> {
    fun findByIdAndOwnerId(id: UUID, ownerId: UUID): EventJpaEntity?

    fun findAllByOwnerIdAndDeletedAtIsNull(ownerId: UUID, pageable: PageRequest): org.springframework.data.domain.Page<EventJpaEntity>
}

@Component
class JpaEventRepository(private val rows: EventJpaRepository) : EventRepository {

    override fun findById(ownerId: UUID, id: UUID): EventRecord? =
        rows.findByIdAndOwnerId(id, ownerId)?.takeIf { it.deletedAt == null }?.toDomain()

    override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EventRecord> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
        val result = rows.findAllByOwnerIdAndDeletedAtIsNull(ownerId, pageable)
        return PageResult(result.content.map { it.toDomain() }, page, size, result.totalElements)
    }

    override fun save(event: EventRecord): EventRecord = rows.save(event.toEntity()).toDomain()

    override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
        val row = rows.findByIdAndOwnerId(id, ownerId) ?: return false
        if (row.deletedAt == null) {
            row.deletedAt = at
            row.updatedAt = at
            rows.save(row)
        }
        return true
    }
}

private fun EventJpaEntity.toDomain() = EventRecord(
    id = id,
    ownerId = ownerId,
    documentId = documentId,
    title = title,
    description = description,
    category = EventCategory.valueOf(category),
    eventDate = eventDate,
    startAt = startAt,
    endAt = endAt,
    timezone = timezone,
    allDay = allDay,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)

private fun EventRecord.toEntity() = EventJpaEntity(
    id = id,
    ownerId = ownerId,
    documentId = documentId,
    title = title,
    description = description,
    category = category.name,
    eventDate = eventDate,
    startAt = startAt,
    endAt = endAt,
    timezone = timezone,
    allDay = allDay,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    version = version,
)
