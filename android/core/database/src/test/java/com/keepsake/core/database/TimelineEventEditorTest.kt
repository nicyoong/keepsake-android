package com.keepsake.core.database

import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventDraft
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class TimelineEventEditorTest {
    private val db by lazy { searchDatabase() }
    private val editor by lazy { RoomTimelineEventEditor(db, db.timelineEventDao()) }
    private val clock = FixedTimelineClock(Instant.parse("2026-04-01T10:00:00Z"), TIMELINE_ZONE)
    private val repository by lazy { RoomTimelineRepository(db.timelineEventDao(), clock) }

    @After
    fun tearDown() = db.close()

    private fun draft(title: String = "Lease renewal") = EventDraft(
        title = title,
        category = EventCategory.CONTRACT_EXPIRATION,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 6, 1)),
        reminderLeadDays = setOf(14, 1),
    )

    @Test
    fun `a manual event is confirmed and linked to its documents`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))

        val id = editor.create(draft().copy(documentIds = listOf("d1")), at = 1_000L)!!
        val event = repository.event(id)!!

        assertTrue(event.userCreated)
        assertEquals(ReviewStatus.CONFIRMED, event.verification)
        assertEquals(listOf("d1"), event.documentIds)
        assertEquals(setOf(14, 1), event.reminderLeadDays)
        assertEquals(EventTiming.DateOnly(LocalDate.of(2026, 6, 1)), event.timing)
    }

    @Test
    fun `editing a machine event records the user status`() = runTest {
        db.timelineEventDao().upsert(timelineEvent("e1", LocalDate.of(2026, 4, 3)))

        assertTrue(editor.update("e1", draft("Corrected title"), at = 2_000L))

        val event = repository.event("e1")!!
        assertEquals("Corrected title", event.title)
        assertEquals(ReviewStatus.EDITED, event.verification)
        assertEquals(EventCategory.CONTRACT_EXPIRATION, event.category)
    }

    @Test
    fun `a user edit survives a reprocessing delete of machine events`() = runTest {
        db.timelineEventDao().upsert(timelineEvent("e1", LocalDate.of(2026, 4, 3)))
        editor.update("e1", draft("Corrected title"), at = 2_000L)

        db.eventDao().deleteMachineForDocument("d1")

        assertNotNull(repository.event("e1"))
    }

    @Test
    fun `complete, reopen, dismiss and review change only their state`() = runTest {
        db.timelineEventDao().upsert(timelineEvent("e1", LocalDate.of(2026, 4, 3)))

        assertTrue(editor.complete("e1", 2_000L))
        assertTrue(repository.event("e1")!!.isCompleted)
        assertTrue(editor.reopen("e1", 3_000L))
        assertFalse(repository.event("e1")!!.isCompleted)
        assertTrue(editor.dismiss("e1", 4_000L))
        assertTrue(repository.event("e1")!!.isDismissed)
        assertTrue(editor.confirm("e1", 5_000L))
        assertEquals(ReviewStatus.CONFIRMED, repository.event("e1")!!.verification)
        assertTrue(editor.reject("e1", 6_000L))
        assertEquals(ReviewStatus.REJECTED, repository.event("e1")!!.verification)
    }

    @Test
    fun `a rejected event leaves the timeline`() = runTest {
        db.timelineEventDao().upsert(timelineEvent("e1", LocalDate.of(2026, 4, 3)))
        editor.reject("e1", 2_000L)

        val snapshot = repository.observe(TimelineQuery(window = TimelineWindow.ALL)).first()

        assertTrue(snapshot.events.isEmpty())
    }

    @Test
    fun `editing an unknown event reports failure`() = runTest {
        assertFalse(editor.update("missing", draft(), at = 1_000L))
    }
}
