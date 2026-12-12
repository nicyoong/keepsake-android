package com.keepsake.server.domain.events

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class EventServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()
    private val documentId = UUID.randomUUID()

    private class FakeEvents : EventRepository {
        val rows = linkedMapOf<UUID, EventRecord>()
        override fun findById(ownerId: UUID, id: UUID): EventRecord? =
            rows[id]?.takeIf { it.ownerId == ownerId && it.deletedAt == null }

        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<EventRecord> {
            val all = rows.values.filter { it.ownerId == ownerId && it.deletedAt == null }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }

        override fun save(event: EventRecord): EventRecord {
            rows[event.id] = event
            return event
        }

        override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
            val row = rows[id]?.takeIf { it.ownerId == ownerId } ?: return false
            rows[id] = row.copy(deletedAt = row.deletedAt ?: at, updatedAt = at)
            return true
        }
    }

    private class FakeDocuments(private val owner: UUID, private val id: UUID) : DocumentRepository {
        override fun findById(ownerId: UUID, id: UUID): DocumentMetadata? =
            if (ownerId == this.owner && id == this.id) row() else null

        override fun findByClientId(ownerId: UUID, clientId: String): DocumentMetadata? = null
        override fun findAll(ownerId: UUID, page: Int, size: Int) = PageResult(emptyList<DocumentMetadata>(), page, size, 0)
        override fun save(document: DocumentMetadata) = document
        override fun softDelete(ownerId: UUID, id: UUID, at: Instant) = false

        private fun row() = DocumentMetadata(
            id = id,
            ownerId = owner,
            clientId = null,
            title = "Lease",
            originalFilename = "lease.pdf",
            mimeType = "application/pdf",
            fileSize = 1,
            documentType = DocumentType.PDF,
            creationDate = null,
            lastModifiedAt = null,
            processingStatus = ProcessingStatus.READY,
            tags = emptyList(),
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )
    }

    private fun service() = EventService(FakeEvents(), FakeDocuments(owner, documentId))

    @Test
    fun dateOnlyEventKeepsTheCivilDateAndNoInstant() {
        val event = service().create(
            owner,
            CreateEventCommand(
                title = " Renewal ",
                description = null,
                category = EventCategory.POLICY_RENEWAL,
                eventDate = LocalDate.of(2026, 3, 1),
                startAt = null,
                endAt = null,
                timezone = "Europe/Paris",
                allDay = true,
                documentId = documentId,
            ),
            now,
        )
        assertEquals(LocalDate.of(2026, 3, 1), event.eventDate)
        assertNull(event.startAt)
        assertNull(event.timezone)
        assertEquals("Renewal", event.title)
    }

    @Test
    fun timedEventKeepsTheZoneAndEnd() {
        val start = Instant.parse("2026-03-01T09:00:00Z")
        val event = service().create(
            owner,
            CreateEventCommand(
                title = "Appointment",
                description = "Clinic",
                category = EventCategory.APPOINTMENT,
                eventDate = null,
                startAt = start,
                endAt = start.plusSeconds(3600),
                timezone = "Europe/Paris",
                allDay = false,
                documentId = null,
            ),
            now,
        )
        assertEquals(start, event.startAt)
        assertEquals("Europe/Paris", event.timezone)
    }

    @Test
    fun mixingDateOnlyAndInstantIsRejected() {
        assertThrows(BadRequestException::class.java) {
            service().create(
                owner,
                CreateEventCommand(
                    "Bad", null, EventCategory.CUSTOM,
                    LocalDate.of(2026, 3, 1), Instant.parse("2026-03-01T09:00:00Z"),
                    null, null, true, null,
                ),
                now,
            )
        }
    }

    @Test
    fun endBeforeStartAndInvalidZoneAreRejected() {
        val start = Instant.parse("2026-03-01T09:00:00Z")
        assertThrows(BadRequestException::class.java) {
            service().create(
                owner,
                CreateEventCommand("Bad", null, EventCategory.CUSTOM, null, start, start.minusSeconds(1), "UTC", false, null),
                now,
            )
        }
        assertThrows(BadRequestException::class.java) {
            service().create(
                owner,
                CreateEventCommand("Bad", null, EventCategory.CUSTOM, null, start, null, "Not/AZone", false, null),
                now,
            )
        }
    }

    @Test
    fun anotherOwnersDocumentIsRejected() {
        val strangerDocument = UUID.randomUUID()
        val eventService = EventService(FakeEvents(), FakeDocuments(UUID.randomUUID(), strangerDocument))
        assertThrows(BadRequestException::class.java) {
            eventService.create(
                owner,
                CreateEventCommand(
                    "Event", null, EventCategory.CUSTOM,
                    LocalDate.of(2026, 3, 1), null, null, null, true, strangerDocument,
                ),
                now,
            )
        }
    }

    @Test
    fun anotherOwnerCannotReadOrDeleteTheEvent() {
        val service = service()
        val event = service.create(
            owner,
            CreateEventCommand("Event", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, null),
            now,
        )
        val stranger = UUID.randomUUID()
        assertThrows(NotFoundException::class.java) { service.get(stranger, event.id) }
        assertThrows(NotFoundException::class.java) { service.delete(stranger, event.id, now) }
    }

    @Test
    fun updateChangesTitleAndBumpsVersion() {
        val service = service()
        val event = service.create(
            owner,
            CreateEventCommand("Old", null, EventCategory.CUSTOM, LocalDate.of(2026, 3, 1), null, null, null, true, null),
            now,
        )
        val updated = service.update(
            owner,
            event.id,
            UpdateEventCommand("New", null, null, null, null, null, null, null, null),
            now.plusSeconds(5),
        )
        assertEquals("New", updated.title)
        assertEquals(event.version + 1, updated.version)
    }
}
