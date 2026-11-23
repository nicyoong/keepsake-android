package com.keepsake.feature.timeline

import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderPolicy
import com.keepsake.domain.timeline.TimelineDocument
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineOverview
import com.keepsake.domain.timeline.TimelineSection
import com.keepsake.domain.timeline.TimelineWindow
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** A draft of a user event while the editor sheet is open. */
data class EventEditorState(
    val eventId: String? = null,
    val title: String = "",
    val description: String = "",
    val category: EventCategory = EventCategory.CUSTOM,
    val date: LocalDate,
    val hasTime: Boolean = false,
    val hour: Int = 9,
    val minute: Int = 0,
    val documentIds: List<String> = emptyList(),
    val leadDays: Set<Int> = setOf(7, 1),
) {
    val isNew: Boolean get() = eventId == null

    val canSave: Boolean get() = title.isNotBlank()
}

/** One immutable value for the whole timeline destination. */
data class TimelineUiState(
    val today: LocalDate,
    val month: YearMonth,
    val zone: ZoneId = ZoneId.systemDefault(),
    val selectedDate: LocalDate? = null,
    val window: TimelineWindow = TimelineWindow.THIS_MONTH,
    val categories: Set<EventCategory> = emptySet(),
    val verification: Set<ReviewStatus> = emptySet(),
    val documentId: String? = null,
    val includeCompleted: Boolean = false,
    val sections: List<TimelineSection> = emptyList(),
    val overview: TimelineOverview = TimelineOverview(),
    val density: Map<LocalDate, Int> = emptyMap(),
    val documents: List<TimelineDocument> = emptyList(),
    val policy: ReminderPolicy = ReminderPolicy(),
    val selected: TimelineEvent? = null,
    val selectedReminders: List<Reminder> = emptyList(),
    val editor: EventEditorState? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val notificationsAllowed: Boolean = true,
    val showNotificationDetails: Boolean = false,
    val message: String? = null,
) {
    val isEmpty: Boolean get() = sections.isEmpty()

    val isFiltered: Boolean
        get() = categories.isNotEmpty() || verification.isNotEmpty() ||
            documentId != null || includeCompleted || selectedDate != null

    /** True when no event exists at all, which is a different empty state from a filter. */
    val hasNoEvents: Boolean get() = overview.total == 0 && sections.isEmpty() && !isFiltered
}

/** One shot requests the screen entry handles. */
sealed interface TimelineUiEvent {
    data class OpenDocument(val documentId: String) : TimelineUiEvent
}
