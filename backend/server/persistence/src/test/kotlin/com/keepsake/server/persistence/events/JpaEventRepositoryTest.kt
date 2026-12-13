package com.keepsake.server.persistence.events

import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageImpl

class JpaEventRepositoryTest {
    private val rows = mockk<EventJpaRepository>()
    private val repository = JpaEventRepository(rows)
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-04-01T10:00:00Z")
    private val row = EventJpaEntity(
        id = id,
        ownerId = owner,
        title = "Rent",
        category = EventCategory.PAYMENT_DUE.name,
        eventDate = LocalDate.parse("2026-04-01"),
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `findById maps a live row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        val event = repository.findById(owner, id)!!
        assertEquals("Rent", event.title)
        assertEquals(LocalDate.parse("2026-04-01"), event.eventDate)
    }

    @Test
    fun `findById hides a deleted row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row.also { it.deletedAt = now }
        assertNull(repository.findById(owner, id))
    }

    @Test
    fun `findAll returns a page and its total`() {
        every { rows.findAllByOwnerIdAndDeletedAtIsNull(owner, any()) } returns PageImpl(listOf(row))
        val page = repository.findAll(owner, page = 0, size = 20)
        assertEquals(1, page.items.size)
        assertEquals(1L, page.total)
    }

    @Test
    fun `save maps the domain to a row`() {
        every { rows.save(any()) } answers { firstArg() }
        val saved = repository.save(
            EventRecord(
                id = id,
                ownerId = owner,
                documentId = null,
                title = "Rent",
                description = null,
                category = EventCategory.PAYMENT_DUE,
                eventDate = LocalDate.parse("2026-04-01"),
                startAt = null,
                endAt = null,
                timezone = null,
                allDay = true,
                createdAt = now,
                updatedAt = now,
            ),
        )
        assertEquals(EventCategory.PAYMENT_DUE, saved.category)
    }

    @Test
    fun `softDelete marks a live row and reports true`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns row
        every { rows.save(row) } returns row
        assertTrue(repository.softDelete(owner, id, now))
        assertEquals(now, row.deletedAt)
    }

    @Test
    fun `softDelete returns false for a missing row`() {
        every { rows.findByIdAndOwnerId(id, owner) } returns null
        assertFalse(repository.softDelete(owner, id, now))
    }
}
