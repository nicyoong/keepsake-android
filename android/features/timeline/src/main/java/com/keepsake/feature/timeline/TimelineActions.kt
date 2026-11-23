package com.keepsake.feature.timeline

import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineWindow
import java.time.LocalDate
import java.time.YearMonth

/** Every interaction the timeline screen can raise. The screen holds no view model. */
data class TimelineActions(
    val setMonth: (YearMonth) -> Unit = {},
    val selectDate: (LocalDate) -> Unit = {},
    val showMonth: () -> Unit = {},
    val setWindow: (TimelineWindow) -> Unit = {},
    val toggleCategory: (EventCategory) -> Unit = {},
    val toggleVerification: (ReviewStatus) -> Unit = {},
    val selectDocument: (String?) -> Unit = {},
    val toggleCompleted: () -> Unit = {},
    val clearFilters: () -> Unit = {},
    val selectEvent: (TimelineEvent?) -> Unit = {},
    val openDocument: (String) -> Unit = {},
    val create: () -> Unit = {},
    val edit: () -> Unit = {},
    val updateEditor: ((EventEditorState) -> EventEditorState) -> Unit = {},
    val saveEditor: () -> Unit = {},
    val cancelEditor: () -> Unit = {},
    val complete: () -> Unit = {},
    val reopen: () -> Unit = {},
    val dismiss: () -> Unit = {},
    val confirm: () -> Unit = {},
    val reject: () -> Unit = {},
    val setReminderEnabled: (Reminder, Boolean) -> Unit = { _, _ -> },
    val setCategoryLeads: (EventCategory, Set<Int>) -> Unit = { _, _ -> },
    val setCategoryEnabled: (EventCategory, Boolean) -> Unit = { _, _ -> },
    val setShowDetails: (Boolean) -> Unit = {},
    val requestNotifications: () -> Unit = {},
    val consumeMessage: () -> Unit = {},
)
