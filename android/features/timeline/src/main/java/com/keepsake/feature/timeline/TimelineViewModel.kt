package com.keepsake.feature.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.reminders.ReminderVisibility
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventDraft
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.ReconcileReminders
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderPolicyRepository
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderScheduler
import com.keepsake.domain.timeline.ReminderState
import com.keepsake.domain.timeline.ScheduleOutcome
import com.keepsake.domain.timeline.SyncEventReminders
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineEventEditor
import com.keepsake.domain.timeline.TimelineQuery
import com.keepsake.domain.timeline.TimelineRepository
import com.keepsake.domain.timeline.TimelineToday
import com.keepsake.domain.timeline.TimelineWindow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns timeline filters, the calendar month, selection, editing and reminder actions.
 * Reads are streamed from the repository, so a change made elsewhere appears without a
 * refresh, and reminders are synchronized after every edit that can move a date.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val repository: TimelineRepository,
    private val editor: TimelineEventEditor,
    private val reminders: ReminderRepository,
    private val policies: ReminderPolicyRepository,
    private val syncReminders: SyncEventReminders,
    private val reconcileReminders: ReconcileReminders,
    private val scheduler: ReminderScheduler,
    private val preferences: ReminderVisibility,
    private val clock: TimelineClock,
) : ViewModel() {

    private val today = TimelineToday.resolve(clock)
    private val query = MutableStateFlow(monthQuery(YearMonth.from(today)))
    private val syncedForReminders = mutableSetOf<String>()
    private val selectedId = MutableStateFlow<String?>(null)
    private val editorState = MutableStateFlow<EventEditorState?>(null)
    private val pendingMessage = MutableStateFlow<String?>(null)
    private val notificationsAllowed = MutableStateFlow(true)
    private val details = MutableStateFlow(preferences.showEventDetails())
    private val _events = Channel<TimelineUiEvent>(Channel.BUFFERED)

    val events: Flow<TimelineUiEvent> = _events.receiveAsFlow()

    private val base = MutableStateFlow(
        TimelineUiState(
            today = today,
            month = YearMonth.from(today),
            zone = clock.zone(),
            showNotificationDetails = details.value,
        ),
    )

    private val selectedContent = selectedId.flatMapLatest { id ->
        if (id == null) {
            flowOf(null to emptyList<Reminder>())
        } else {
            combine(repository.observeEvent(id), reminders.observeForEvent(id)) { event, rows ->
                event to rows
            }
        }
    }

    private val settings = combine(notificationsAllowed, details) { allowed, show -> allowed to show }

    val uiState: StateFlow<TimelineUiState> = combine(
        base,
        selectedContent,
        editorState,
        pendingMessage,
        settings,
    ) { state, (selected, eventReminders), draft, notice, (allowed, showDetails) ->
        state.copy(
            selected = selected?.takeUnless {
                it.isDismissed || it.verification == ReviewStatus.REJECTED
            },
            selectedReminders = eventReminders,
            editor = draft,
            message = notice,
            notificationsAllowed = allowed,
            showNotificationDetails = showDetails,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), base.value)

    init {
        viewModelScope.launch {
            query.flatMapLatest { request -> repository.observe(request).catch { emitError(it) } }
                .collect { snapshot ->
                    val request = query.value
                    snapshot.events
                        .filter { it.category.deadline && !it.needsReview && !it.isCompleted && !it.isDismissed }
                        .filter { it.id !in syncedForReminders }
                        .forEach { event ->
                            syncedForReminders += event.id
                            viewModelScope.launch { sync(event.id) }
                        }
                    base.update {
                        it.copy(
                            sections = snapshot.sections,
                            window = request.window,
                            categories = request.categories,
                            verification = request.verification,
                            documentId = request.documentId,
                            includeCompleted = request.includeCompleted,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
        }
        viewModelScope.launch {
            repository.observeOverview().catch { emitError(it) }.collect { overview ->
                base.update { it.copy(overview = overview) }
            }
        }
        viewModelScope.launch {
            query.flatMapLatest { repository.observeDensity(YearMonth.from(it.from ?: today)) }
                .collect { density -> base.update { it.copy(density = density) } }
        }
        viewModelScope.launch {
            policies.observe().collect { policy -> base.update { it.copy(policy = policy) } }
        }
        viewModelScope.launch {
            val documents = runCatching { repository.documents() }.getOrDefault(emptyList())
            base.update { it.copy(documents = documents) }
        }
        viewModelScope.launch {
            notificationsAllowed.value = runCatching { scheduler.notificationsAllowed() }
                .getOrDefault(true)
        }
    }

    fun setMonth(month: YearMonth) {
        base.update { it.copy(month = month, selectedDate = null) }
        query.value = monthQuery(month)
        selectedId.value = null
    }

    fun selectDate(date: LocalDate) {
        base.update { it.copy(selectedDate = date, month = YearMonth.from(date)) }
        query.value = TimelineQuery(
            window = TimelineWindow.RANGE,
            from = date,
            to = date,
            includeCompleted = query.value.includeCompleted,
        )
        selectedId.value = null
    }

    fun showMonth() {
        base.update { it.copy(selectedDate = null) }
        query.value = monthQuery(base.value.month)
    }

    fun setWindow(window: TimelineWindow) {
        base.update { it.copy(selectedDate = null) }
        query.value = query.value.copy(
            window = window,
            from = null,
            to = null,
            includeCompleted = window == TimelineWindow.PAST || window == TimelineWindow.ALL,
        )
    }

    fun toggleCategory(category: EventCategory) =
        query.update { it.copy(categories = it.categories.toggle(category)) }

    fun toggleVerification(status: ReviewStatus) =
        query.update { it.copy(verification = it.verification.toggle(status)) }

    fun setDocument(documentId: String?) = query.update { it.copy(documentId = documentId) }

    fun toggleCompleted() = query.update { it.copy(includeCompleted = !it.includeCompleted) }

    fun clearFilters() {
        base.update { it.copy(selectedDate = null) }
        query.value = monthQuery(base.value.month)
    }

    fun select(event: TimelineEvent?) {
        selectedId.value = event?.id
    }

    fun openDocument(documentId: String) {
        viewModelScope.launch { _events.send(TimelineUiEvent.OpenDocument(documentId)) }
    }

    fun openEvent(id: String?) {
        if (id == null) return
        viewModelScope.launch {
            val event = repository.event(id) ?: return@launch
            val date = event.dateIn(clock.zone()) ?: return@launch
            base.update { it.copy(month = YearMonth.from(date), selectedDate = null) }
            query.value = monthQuery(YearMonth.from(date))
            selectedId.value = event.id
        }
    }

    fun startCreate() {
        editorState.value = EventEditorState(date = base.value.selectedDate ?: today)
    }

    fun startEdit(event: TimelineEvent? = uiState.value.selected) {
        event ?: return
        val start = event.startInstant(clock.zone())?.atZone(clock.zone())
        editorState.value = EventEditorState(
            eventId = event.id,
            title = event.title,
            description = event.description.orEmpty(),
            category = event.category,
            date = event.dateIn(clock.zone()) ?: today,
            hasTime = event.timing is EventTiming.Timed,
            hour = start?.hour ?: 9,
            minute = start?.minute ?: 0,
            documentIds = event.documentIds,
            leadDays = event.reminderLeadDays ?: emptySet(),
        )
    }

    fun updateEditor(change: (EventEditorState) -> EventEditorState) {
        editorState.value = editorState.value?.let(change)
    }

    fun cancelEditor() {
        editorState.value = null
    }

    fun saveEditor() {
        val draft = editorState.value ?: return
        if (!draft.canSave) return
        editorState.value = null
        viewModelScope.launch {
            val at = clock.now().toEpochMilli()
            val id = if (draft.eventId == null) {
                editor.create(draft.toDraft(), at)
            } else {
                draft.eventId.takeIf { editor.update(it, draft.toDraft(), at) }
            }
            if (id == null) {
                showMessage("The event could not be saved")
                return@launch
            }
            sync(id)
            selectedId.value = id
            showMessage(if (draft.isNew) "Event created" else "Event updated")
        }
    }

    fun completeSelected() = changeSelected("Event completed") { event ->
        editor.complete(event.id, clock.now().toEpochMilli())
    }

    fun reopenSelected() = changeSelected("Event reopened") { event ->
        editor.reopen(event.id, clock.now().toEpochMilli())
    }

    fun dismissSelected() = changeSelected("Event dismissed") { event ->
        editor.dismiss(event.id, clock.now().toEpochMilli())
    }

    fun confirmSelected() = changeSelected("Event confirmed") { event ->
        editor.confirm(event.id, clock.now().toEpochMilli())
    }

    fun rejectSelected() = changeSelected("Event rejected") { event ->
        editor.reject(event.id, clock.now().toEpochMilli())
    }

    fun setReminderEnabled(reminder: Reminder, enabled: Boolean) {
        viewModelScope.launch {
            val at = clock.now().toEpochMilli()
            if (!enabled) {
                scheduler.cancel(reminder.id)
                reminders.setEnabled(reminder.id, false, at)
                return@launch
            }
            if (!reminder.triggerAt.isAfter(clock.now())) {
                showMessage("This reminder time has passed")
                return@launch
            }
            reminders.setEnabled(reminder.id, true, at)
            val active = reminder.copy(enabled = true, state = ReminderState.SCHEDULED)
            when (scheduler.schedule(active)) {
                ScheduleOutcome.SCHEDULED -> reminders.markScheduled(listOf(reminder.id), at)
                ScheduleOutcome.NOTIFICATIONS_DISABLED -> {
                    notificationsAllowed.value = false
                    showMessage("Turn on notifications to receive reminders")
                }
                ScheduleOutcome.FAILED -> showMessage("The reminder could not be scheduled")
            }
        }
    }

    fun setCategoryLeads(category: EventCategory, leads: Set<Int>) {
        viewModelScope.launch {
            val saved = policies.save(
                policies.current().withLeads(category, leads),
                clock.now().toEpochMilli(),
            )
            if (!saved) {
                showMessage("Reminder settings were not saved")
                return@launch
            }
            resyncVisible()
        }
    }

    fun setCategoryEnabled(category: EventCategory, enabled: Boolean) {
        viewModelScope.launch {
            policies.save(
                policies.current().withEnabled(category, enabled),
                clock.now().toEpochMilli(),
            )
            resyncVisible()
        }
    }

    fun setShowNotificationDetails(show: Boolean) {
        preferences.setShowEventDetails(show)
        details.value = show
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            notificationsAllowed.value = granted || scheduler.notificationsAllowed()
            if (notificationsAllowed.value) {
                reconcileReminders.reconcile()
                showMessage("Reminders are on")
            } else {
                showMessage("Reminders stay in Keepsake but cannot notify")
            }
        }
    }

    fun refreshNotifications() {
        viewModelScope.launch {
            notificationsAllowed.value = runCatching { scheduler.notificationsAllowed() }
                .getOrDefault(true)
        }
    }

    fun consumeMessage() {
        pendingMessage.value = null
    }

    private fun changeSelected(
        notice: String,
        action: suspend (TimelineEvent) -> Boolean,
    ) {
        val event = uiState.value.selected ?: return
        viewModelScope.launch {
            if (!action(event)) {
                showMessage("The event could not be changed")
                return@launch
            }
            sync(event.id)
            selectedId.value = null
            showMessage(notice)
        }
    }

    private suspend fun sync(eventId: String) {
        runCatching { syncReminders.sync(eventId) }
            .onSuccess { result -> if (result.failed > 0) notificationsAllowed.value = false }
    }

    private suspend fun resyncVisible() {
        uiState.value.sections.flatMap { it.events }.forEach { sync(it.id) }
    }

    private fun showMessage(text: String) {
        pendingMessage.value = text
    }

    private fun emitError(cause: Throwable) {
        base.update {
            it.copy(
                isLoading = false,
                errorMessage = cause.message ?: "The timeline could not be read",
            )
        }
    }

    private fun monthQuery(month: YearMonth) = TimelineQuery(
        window = TimelineWindow.RANGE,
        from = month.atDay(1),
        to = month.atEndOfMonth(),
    )

    private fun EventEditorState.toDraft(): EventDraft {
        val timing = if (hasTime) {
            EventTiming.Timed(
                LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(clock.zone()).toInstant(),
            )
        } else {
            EventTiming.DateOnly(date)
        }
        return EventDraft(
            title = title.trim(),
            description = description.trim().takeIf { it.isNotEmpty() },
            category = category,
            timing = timing,
            documentIds = documentIds,
            reminderLeadDays = leadDays,
        )
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value
}
