package com.keepsake.server.domain.events

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EventServiceEdgeTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()
    private val docId = UUID.randomUUID()

    private class FakeEvents : EventRepository {
        val rows = linkedMapOf<UUID, EventRecord>()
        override fun findById(ownerId: UUID, id: UUID): EventRecord? =
            rows[id]?.takeIf { it.ownerId == ownerId && it.deletedAt == null }
        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EventRecord> {
            val all = rows.values.filter { it.ownerId == ownerId && it.deletedAt == null }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }
        override fun save(event: EventRecord): EventRecord { rows[event.id] = event; return event }
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
            val row = rows[id]?.takeIf { it.ownerId == ownerId } ?: return false
            rows[id] = row.copy(deletedAt = row.deletedAt ?: at, updatedAt = at); return true
        }
    }

    private class FakeDocs(private val owner: UUID, private val id: UUID) : DocumentRepository {
        override fun findById(ownerId: UUID, id: UUID): DocumentMetadata? =
            if (ownerId == this.owner && id == this.id) row() else null
        override fun findByClientId(ownerId: UUID, clientId: String) = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<DocumentMetadata>(), page, size, 0)
        override fun save(document: DocumentMetadata) = document
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false
        private fun row() = DocumentMetadata(
            id, owner, null, "Doc", "d.pdf", "application/pdf", 1,
            DocumentType.PDF, null, null, ProcessingStatus.READY, emptyList(), Instant.EPOCH, Instant.EPOCH,
        )
    }

    private fun service() = EventService(FakeEvents(), FakeDocs(owner, docId))

    @Test
    fun `a date only event missing its date is rejected`() {
        assertThrows(BadRequestException::class.java) {
            service().create(owner, CreateEventCommand("X", null, EventCategory.CUSTOM, null, null, null, null, true, null), now)
        }
    }

    @Test
    fun `a timed event missing startAt is rejected`() {
        assertThrows(BadRequestException::class.java) {
            service().create(owner, CreateEventCommand("X", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, "UTC", false, null), now)
        }
    }

    @Test
    fun `an overlong title is rejected`() {
        assertThrows(BadRequestException::class.java) {
            service().create(owner, CreateEventCommand("x".repeat(301), null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, null), now)
        }
    }

    @Test
    fun `an unknown document on the event is rejected`() {
        assertThrows(BadRequestException::class.java) {
            service().create(owner, CreateEventCommand("X", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, UUID.randomUUID()), now)
        }
    }

    @Test
    fun `update switches a date only event to timed with a valid zone`() {
        val service = service()
        val event = service.create(owner, CreateEventCommand("D", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, null), now)
        val start = Instant.parse("2026-03-01T09:00:00Z")
        val updated = service.update(owner, event.id, UpdateEventCommand(null, null, null, null, start, null, "Europe/Paris", false, null), now.plusSeconds(5))
        assertEquals(start, updated.startAt)
        assertEquals("Europe/Paris", updated.timezone)
        assertTrue(!updated.allDay)
    }

    @Test
    fun `update keeps the existing document when the command omits it`() {
        val service = service()
        val event = service.create(owner, CreateEventCommand("D", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, docId), now)
        val updated = service.update(owner, event.id, UpdateEventCommand("New", null, null, null, null, null, null, null, null), now.plusSeconds(5))
        assertEquals(docId, updated.documentId)
        assertEquals("New", updated.title)
    }

    @Test
    fun `page and size bounds are validated on list`() {
        val service = service()
        assertThrows(BadRequestException::class.java) { service.list(owner, -1, 10) }
        assertThrows(BadRequestException::class.java) { service.list(owner, 0, 0) }
        assertThrows(BadRequestException::class.java) { service.list(owner, 0, 101) }
        assertEquals(0, service.list(owner, 0, 10).total)
    }
}
