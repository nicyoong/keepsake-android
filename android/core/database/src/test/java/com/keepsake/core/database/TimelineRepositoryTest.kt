package com.keepsake.core.database

import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.FixedTimelineClock
import com.keepsake.domain.timeline.TimelineQuery
import com.keepsake.domain.timeline.TimelineWindow
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class TimelineRepositoryTest {
    private val db by lazy { searchDatabase() }
    private val clock = FixedTimelineClock(Instant.parse("2026-04-01T10:00:00Z"), TIMELINE_ZONE)
    private val repository by lazy { RoomTimelineRepository(db.timelineEventDao(), clock) }

    @After
    fun tearDown() = db.close()

    private suspend fun seed() {
        db.documentDao().upsert(documentEntity("d1", title = "Invoice"))
        db.documentDao().upsert(documentEntity("d2", title = "Renewal notice"))
        db.timelineEventDao().upsert(timelineEvent("e1", LocalDate.of(2026, 4, 3), documentId = "d1"))
        db.timelineEventDao().upsert(
            timelineEvent("e2", LocalDate.of(2026, 4, 3), documentId = "d2", verification = "CONFIRMED"),
        )
        db.timelineEventDao().insertLinks(listOf(eventLink("e1", "d1"), eventLink("e2", "d2")))
        db.timelineEventDao().upsert(timelineEvent("e3", LocalDate.of(2026, 3, 20), title = "Tax payment"))
        db.timelineEventDao().upsert(timelineEvent("e4", LocalDate.of(2026, 4, 1), title = "Today rent"))
    }

    @Test
    fun `rows from two documents become one event with two sources`() = runTest {
        seed()

        val snapshot = repository.observe(TimelineQuery(window = TimelineWindow.UPCOMING))
            .first()

        val merged = snapshot.events.first { it.title == "Payment due" }
        assertEquals(2, merged.sources.size)
        assertEquals(setOf("d1", "d2"), merged.documentIds.toSet())
        assertEquals(1, snapshot.events.count { it.title == "Payment due" })
    }

    @Test
    fun `a window filters and orders in the database`() = runTest {
        seed()

        val today = repository.observe(TimelineQuery(window = TimelineWindow.TODAY)).first()
        val past = repository.observe(TimelineQuery(window = TimelineWindow.PAST)).first()

        assertEquals(listOf("Today rent"), today.events.map { it.title })
        assertEquals(listOf("Tax payment"), past.events.map { it.title })
        assertEquals(LocalDate.of(2026, 4, 1), today.sections.single().date)
    }

    @Test
    fun `date only events keep no instant and timed events keep one`() = runTest {
        seed()
        val start = Instant.parse("2026-04-02T14:00:00Z")
        db.timelineEventDao().upsert(
            timelineEvent("e5", null, title = "Appointment", startAt = start.toEpochMilli())
                .copy(category = "APPOINTMENT", allDay = false),
        )

        val events = repository.observe(TimelineQuery(window = TimelineWindow.UPCOMING)).first().events

        assertTrue(events.first { it.title == "Payment due" }.timing is EventTiming.DateOnly)
        assertEquals(start, events.first { it.id == "e5" }.timing.let { (it as EventTiming.Timed).start })
    }

    @Test
    fun `filters by category and document run in SQL`() = runTest {
        seed()

        val byCategory = repository.observe(
            TimelineQuery(window = TimelineWindow.ALL, categories = setOf(EventCategory.PAYMENT_DUE)),
        ).first()
        val byDocument = repository.observe(
            TimelineQuery(window = TimelineWindow.ALL, documentId = "d2"),
        ).first()

        assertEquals(3, byCategory.events.size)
        assertEquals(listOf("Payment due"), byDocument.events.map { it.title })
    }

    @Test
    fun `completed rows are hidden unless requested`() = runTest {
        db.timelineEventDao().upsert(
            timelineEvent("e1", LocalDate.of(2026, 3, 1), completedAt = 9L),
        )

        val open = repository.observe(TimelineQuery(window = TimelineWindow.ALL)).first()
        val all = repository.observe(
            TimelineQuery(window = TimelineWindow.ALL, includeCompleted = true),
        ).first()

        assertTrue(open.events.isEmpty())
        assertEquals(1, all.events.size)
    }

    @Test
    fun `density counts events per local day`() = runTest {
        seed()

        val density = repository.observeDensity(java.time.YearMonth.of(2026, 4)).first()

        assertEquals(2, density[LocalDate.of(2026, 4, 3)])
        assertEquals(1, density[LocalDate.of(2026, 4, 1)])
        assertFalse(density.containsKey(LocalDate.of(2026, 3, 20)))
    }

    @Test
    fun `overview counts today, overdue and upcoming deadlines`() = runTest {
        seed()

        val overview = repository.observeOverview(soonDays = 30).first()

        assertEquals(1, overview.today)
        assertEquals(1, overview.overdue)
        assertEquals(3, overview.upcoming)
        assertEquals("Today rent", overview.next?.title)
    }
}
