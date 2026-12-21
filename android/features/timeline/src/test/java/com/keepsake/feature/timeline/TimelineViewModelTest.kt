package com.keepsake.feature.timeline

import com.keepsake.core.reminders.ReminderVisibility
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.DateWindow
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventDraft
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.FixedTimelineClock
import com.keepsake.domain.timeline.ReconcileReminders
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderPlan
import com.keepsake.domain.timeline.ReminderPolicy
import com.keepsake.domain.timeline.ReminderPolicyRepository
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderState
import com.keepsake.domain.timeline.ReminderType
import com.keepsake.domain.timeline.ReminderScheduler
import com.keepsake.domain.timeline.ScheduleOutcome
import com.keepsake.domain.timeline.SyncEventReminders
import com.keepsake.domain.timeline.TimelineDocument
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineEventEditor
import com.keepsake.domain.timeline.TimelineGrouping
import com.keepsake.domain.timeline.TimelineOverview
import com.keepsake.domain.timeline.TimelineQuery
import com.keepsake.domain.timeline.TimelineRepository
import com.keepsake.domain.timeline.TimelineSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 4, 1)
    private val clock = FixedTimelineClock(today.atStartOfDay(zone).plusHours(10).toInstant(), zone)

    private val event = TimelineEvent(
        id = "e1",
        title = "Insurance renewal",
        description = "Policy renewal",
        category = EventCategory.POLICY_RENEWAL,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 10)),
        confidence = Confidence.HIGH,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private val repository = FakeRepository(
        listOf(event),
    )
    private val editor = FakeEditor()
    private val reminders = FakeReminders()
    private val policies = FakePolicies()
    private val scheduler = FakeScheduler()
    private val visibility = FakeVisibility()

    private fun viewModel(): TimelineViewModel {
        val sync = SyncEventReminders(repository, reminders, policies, scheduler, clock)
        return TimelineViewModel(
            repository = repository,
            editor = editor,
            reminders = reminders,
            policies = policies,
            syncReminders = sync,
            reconcileReminders = ReconcileReminders(reminders, scheduler, clock),
            scheduler = scheduler,
            preferences = visibility,
            clock = clock,
        )
    }

    @Test
    fun `the current month loads sections and the overview`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        val state = model.uiState.value
        assertEquals(YearMonth.of(2026, 4), state.month)
        assertEquals(listOf("e1"), state.sections.flatMap { it.events }.map { it.id })
        assertEquals(1, state.overview.total)
        assertFalse(state.isLoading)
    }

    @Test
    fun `selecting a date asks the database for that one day`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.selectDate(LocalDate.of(2026, 4, 10))
        advanceUntilIdle()

        assertEquals(LocalDate.of(2026, 4, 10), repository.lastQuery?.from)
        assertEquals(LocalDate.of(2026, 4, 10), repository.lastQuery?.to)
        assertEquals(LocalDate.of(2026, 4, 10), model.uiState.value.selectedDate)
    }

    @Test
    fun `creating an event saves it and closes the editor`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.startCreate()
        model.updateEditor { it.copy(title = "Car service", date = LocalDate.of(2026, 5, 4)) }
        model.saveEditor()
        advanceUntilIdle()

        assertEquals("Car service", editor.created?.title)
        assertEquals(EventTiming.DateOnly(LocalDate.of(2026, 5, 4)), editor.created?.timing)
        assertNull(model.uiState.value.editor)
        assertEquals("Event created", model.uiState.value.message)
    }

    @Test
    fun `editing fills the draft from the selected event`() = runTest {
        repository.selected = event
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()
        model.select(event)
        advanceUntilIdle()

        model.startEdit(event)
        advanceUntilIdle()

        val draft = model.uiState.value.editor!!
        assertEquals("e1", draft.eventId)
        assertEquals(EventCategory.POLICY_RENEWAL, draft.category)
        assertFalse(draft.hasTime)
    }

    @Test
    fun `confirming an extracted event records the decision`() = runTest {
        repository.selected = event
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()
        model.select(event)
        advanceUntilIdle()

        model.confirmSelected()
        advanceUntilIdle()

        assertEquals(listOf("e1"), editor.confirmed)
        assertEquals("Event confirmed", model.uiState.value.message)
    }

    @Test
    fun `changing category leads saves the policy and resyncs visible events`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.setCategoryLeads(EventCategory.PAYMENT_DUE, setOf(10, 2))
        advanceUntilIdle()

        assertEquals(setOf(10, 2), policies.saved.value.leads[EventCategory.PAYMENT_DUE])
        assertTrue(reminders.stored.isNotEmpty())
    }

    @Test
    fun `a denied permission keeps reminders and reports the limit`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        scheduler.allowed = false
        model.onNotificationPermissionResult(false)
        advanceUntilIdle()

        assertFalse(model.uiState.value.notificationsAllowed)
        assertEquals("Reminders stay in Keepsake but cannot notify", model.uiState.value.message)
    }

    private class FakeRepository(events: List<TimelineEvent>) : TimelineRepository {
        var lastQuery: TimelineQuery? = null
        var selected: TimelineEvent? = null
        private val snapshot = MutableStateFlow(
            TimelineSnapshot(
                window = DateWindow(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)),
                events = events,
                sections = TimelineGrouping.group(events, ZoneId.of("Europe/Berlin")),
                hasMore = false,
            ),
        )

        override fun observe(query: TimelineQuery): Flow<TimelineSnapshot> {
            lastQuery = query
            return snapshot
        }

        override fun observeOverview(soonDays: Int): Flow<TimelineOverview> =
            flowOf(TimelineOverview(today = 0, overdue = 0, upcoming = 1, total = 1))

        override fun observeDensity(month: YearMonth): Flow<Map<LocalDate, Int>> =
            flowOf(mapOf(LocalDate.of(2026, 4, 10) to 1))

        override fun observeEvent(id: String): Flow<TimelineEvent?> = flowOf(selected)

        override suspend fun event(id: String): TimelineEvent? =
            selected?.takeIf { it.id == id } ?: snapshot.value.events.firstOrNull { it.id == id }

        override suspend fun documents(): List<TimelineDocument> =
            listOf(TimelineDocument("d1", "Policy", "PDF"))
    }

    @Test
    fun `selected event actions call the editor and report the result`() = runTest {
        repository.selected = event
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        suspend fun act(action: () -> Unit, expected: String) {
            model.select(event)
            advanceUntilIdle()
            action()
            advanceUntilIdle()
            assertEquals(expected, model.uiState.value.message)
            assertNull(model.uiState.value.selected)
        }
        act({ model.completeSelected() }, "Event completed")
        act({ model.reopenSelected() }, "Event reopened")
        act({ model.dismissSelected() }, "Event dismissed")
        act({ model.rejectSelected() }, "Event rejected")
        assertEquals(
            listOf("complete:e1", "reopen:e1", "dismiss:e1", "reject:e1"),
            editor.changes,
        )
    }

    @Test
    fun `a failed event action keeps the selection and reports the error`() = runTest {
        editor.failComplete = true
        repository.selected = event
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()
        model.select(event)
        advanceUntilIdle()

        model.completeSelected()
        advanceUntilIdle()

        assertEquals("The event could not be changed", model.uiState.value.message)
        assertEquals("e1", model.uiState.value.selected?.id)
    }

    @Test
    fun `opening an event navigates to its month and selects it`() = runTest {
        repository.selected = event
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.openEvent("missing")
        model.openEvent(null)
        model.openEvent("e1")
        advanceUntilIdle()

        assertEquals(YearMonth.of(2026, 4), model.uiState.value.month)
        assertEquals("e1", model.uiState.value.selected?.id)
        assertEquals(LocalDate.of(2026, 4, 1), repository.lastQuery?.from)
    }

    @Test
    fun `opening a document emits one navigation event`() = runTest {
        val model = viewModel()
        val event = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            model.events.first()
        }

        model.openDocument("d1")
        advanceUntilIdle()

        assertEquals(TimelineUiEvent.OpenDocument("d1"), event.await())
    }

    @Test
    fun `a reminder in the past is refused and a disabled one is cancelled`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.setReminderEnabled(reminder(clock.now().minusSeconds(60)), true)
        advanceUntilIdle()
        assertEquals("This reminder time has passed", model.uiState.value.message)

        model.consumeMessage()
        advanceUntilIdle()
        model.setReminderEnabled(reminder(clock.now().plusSeconds(3600)), false)
        advanceUntilIdle()
        assertEquals(listOf("r1"), scheduler.cancelled)
        assertEquals(listOf("r1" to false), reminders.toggled)
    }

    @Test
    fun `enabling a future reminder schedules it and records the mark`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.setReminderEnabled(reminder(clock.now().plusSeconds(3600)), true)
        advanceUntilIdle()

        assertEquals("r1", scheduler.scheduled.last())
        assertEquals(listOf("r1"), reminders.scheduledMarks.last())
        assertEquals(listOf("r1" to true), reminders.toggled)
    }

    @Test
    fun `scheduling failures report their status`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()
        val future = reminder(clock.now().plusSeconds(3600))

        scheduler.outcome = ScheduleOutcome.NOTIFICATIONS_DISABLED
        model.setReminderEnabled(future, true)
        advanceUntilIdle()
        assertFalse(model.uiState.value.notificationsAllowed)
        assertEquals("Turn on notifications to receive reminders", model.uiState.value.message)

        model.consumeMessage()
        scheduler.outcome = ScheduleOutcome.FAILED
        model.setReminderEnabled(future, true)
        advanceUntilIdle()
        assertEquals("The reminder could not be scheduled", model.uiState.value.message)
    }

    @Test
    fun `notification details preference is stored and shown`() = runTest {
        val model = viewModel()
        backgroundScope.launch { model.uiState.collect { } }
        advanceUntilIdle()

        model.setShowNotificationDetails(true)
        advanceUntilIdle()

        assertTrue(visibility.showEventDetails())
        assertTrue(model.uiState.value.showNotificationDetails)
    }

    private fun reminder(triggerAt: Instant) = Reminder(
        id = "r1",
        eventId = "e1",
        triggerAt = triggerAt,
        type = ReminderType.LEAD_1_DAY,
        notificationId = 1,
        createdAt = 1L,
    )

    private class FakeEditor : TimelineEventEditor {
        var created: EventDraft? = null
        val confirmed = mutableListOf<String>()
        val changes = mutableListOf<String>()
        var failComplete = false
        override suspend fun create(draft: EventDraft, at: Long): String? {
            created = draft
            return "event:user:1"
        }
        override suspend fun update(id: String, draft: EventDraft, at: Long): Boolean {
            created = draft
            return true
        }
        override suspend fun complete(id: String, at: Long): Boolean {
            changes += "complete:$id"
            return !failComplete
        }
        override suspend fun reopen(id: String, at: Long): Boolean {
            changes += "reopen:$id"
            return true
        }
        override suspend fun dismiss(id: String, at: Long): Boolean {
            changes += "dismiss:$id"
            return true
        }
        override suspend fun confirm(id: String, at: Long): Boolean {
            confirmed += id
            return true
        }
        override suspend fun reject(id: String, at: Long): Boolean {
            changes += "reject:$id"
            return true
        }
    }

    private class FakeReminders : ReminderRepository {
        val stored = mutableListOf<Reminder>()
        val toggled = mutableListOf<Pair<String, Boolean>>()
        val scheduledMarks = mutableListOf<List<String>>()
        override fun observeForEvent(eventId: String): Flow<List<Reminder>> =
            flowOf(stored.filter { it.eventId == eventId })
        override suspend fun byId(id: String): Reminder? = stored.firstOrNull { it.id == id }
        override suspend fun pending(now: Instant, limit: Int): List<Reminder> = stored
        override suspend fun replaceForEvent(
            eventId: String,
            plans: List<ReminderPlan>,
            at: Long,
        ): List<Reminder> {
            stored.removeAll { it.eventId == eventId }
            stored += plans.map { it.toReminder(at) }
            return stored
        }
        override suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Boolean {
            toggled += id to enabled
            return true
        }
        override suspend fun markScheduled(ids: List<String>, at: Long): Int {
            scheduledMarks += ids
            return ids.size
        }
        override suspend fun markDelivered(id: String, at: Long): Boolean = true
        override suspend fun markFailed(id: String, reason: String, at: Long): Boolean = true
        override suspend fun cancel(id: String, at: Long): Boolean = true
        override suspend fun cancelForEvent(eventId: String, at: Long): Int = 0
    }

    private class FakePolicies : ReminderPolicyRepository {
        val saved = MutableStateFlow(ReminderPolicy())
        override fun observe(): Flow<ReminderPolicy> = saved
        override suspend fun current(): ReminderPolicy = saved.value
        override suspend fun save(policy: ReminderPolicy, at: Long): Boolean {
            saved.value = policy
            return true
        }
    }

    private class FakeScheduler : ReminderScheduler {
        val scheduled = mutableListOf<String>()
        val cancelled = mutableListOf<String>()
        var allowed = true
        var outcome = ScheduleOutcome.SCHEDULED
        override suspend fun schedule(reminder: Reminder): ScheduleOutcome {
            scheduled += reminder.id
            return outcome
        }
        override suspend fun cancel(reminderId: String) {
            cancelled += reminderId
        }
        override suspend fun cancelEvent(eventId: String) = Unit
        override suspend fun isScheduled(reminderId: String): Boolean = false
        override suspend fun notificationsAllowed(): Boolean = allowed
    }

    private class FakeVisibility : ReminderVisibility {
        private var details = false
        override fun showEventDetails(): Boolean = details
        override fun setShowEventDetails(show: Boolean) {
            details = show
        }
    }
}
