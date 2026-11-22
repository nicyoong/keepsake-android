package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class EventDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val events get() = db.eventDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `an event keeps its date only value and instant`() = runTest {
        events.upsert(event("ev1", LocalDate.of(2024, 1, 15), null))
        val stored = events.byId("ev1")!!
        assertEquals("Lease start", stored.title)
        assertEquals(LocalDate.of(2024, 1, 15), stored.eventDate)
        assertNull(stored.startAt)
    }

    @Test
    fun `events are read for their document in date order`() = runTest {
        db.documentDao().upsert(doc("d1"))
        events.upsert(event("ev2", LocalDate.of(2025, 3, 1), null, documentId = "d1"))
        events.upsert(event("ev1", LocalDate.of(2024, 1, 15), null, documentId = "d1"))

        assertEquals(listOf("ev1", "ev2"), events.observeForDocument("d1").first().map { it.id })
    }

    @Test
    fun `machine events can be replaced while a confirmed event is kept`() = runTest {
        db.documentDao().upsert(doc("d1"))
        events.upsert(
            event("ev1", LocalDate.of(2024, 1, 15), null, documentId = "d1")
                .copy(verificationStatus = "MACHINE"),
        )
        events.upsert(
            event("ev2", LocalDate.of(2025, 2, 1), null, documentId = "d1")
                .copy(verificationStatus = "CONFIRMED"),
        )

        events.deleteMachineForDocument("d1")

        assertEquals(listOf("ev2"), events.byDocument("d1").map { it.id })
    }

    @Test
    fun `deleting a document keeps the event and clears its link`() = runTest {
        db.documentDao().upsert(doc("d1"))
        events.upsert(event("ev1", LocalDate.of(2024, 1, 15), null, documentId = "d1"))

        db.documentDao().delete("d1")

        assertNull(events.byId("ev1")?.documentId)
    }
}

internal fun event(
    id: String,
    date: LocalDate?,
    startAt: Long?,
    documentId: String? = null,
) = EventEntity(
    id = id,
    documentId = documentId,
    entityId = null,
    title = "Lease start",
    description = null,
    eventDate = date,
    startAt = startAt,
    location = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)
