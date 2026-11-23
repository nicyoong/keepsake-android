package com.keepsake.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.domain.timeline.DeadlineEvaluator
import com.keepsake.domain.timeline.FixedTimelineClock
import com.keepsake.domain.timeline.TimelineSection
import com.keepsake.domain.timeline.TimelineWindow

/** The timeline destination. Every value comes from [TimelineUiState]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    state: TimelineUiState,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val evaluator = remember(state.today, state.zone) {
        DeadlineEvaluator(
            FixedTimelineClock(state.today.atStartOfDay(state.zone).toInstant(), state.zone),
        )
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        actions.consumeMessage()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding).testTag(TIMELINE_LIST),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Timeline",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    IconButton(onClick = { settingsOpen = true }) {
                        Icon(KeepsakeIcons.Settings, contentDescription = "Reminder settings")
                    }
                }
            }
            item(key = "overview") { TimelineOverviewRow(state, evaluator) }
            item(key = "month") { MonthNavigator(state, actions) }
            item(key = "calendar") {
                TimelineCalendar(
                    month = state.month,
                    today = state.today,
                    selectedDate = state.selectedDate,
                    density = state.density,
                    onSelectDate = actions.selectDate,
                )
            }
            item(key = "chips") { TimelineWindowChips(state, actions) { filtersOpen = true } }
            when {
                state.isLoading -> item(key = "loading") {
                    KeepsakeLoadingIndicator(Modifier.padding(Dimens.SpacingXl))
                }
                state.errorMessage != null -> item(key = "error") {
                    KeepsakeErrorState(
                        message = state.errorMessage,
                        title = "The timeline could not be read",
                    )
                }
                state.sections.isEmpty() -> item(key = "empty") {
                    TimelineEmptyState(
                        state = state,
                        onCreate = actions.create,
                        onClearFilters = actions.clearFilters,
                        onShowMonth = actions.showMonth,
                    )
                }
                else -> state.sections.forEach { section ->
                    item(key = "header-${section.date}") {
                        TimelineDateHeader(section, state)
                    }
                    items(section.events, key = { it.id }) { event ->
                        val deadlineState = evaluator.state(event)
                        TimelineEventCard(
                            event = event,
                            zone = state.zone,
                            deadlineState = deadlineState,
                            deadlineLabel = TimelineFormat.deadlineLabel(
                                deadlineState,
                                evaluator.daysUntil(event),
                            ),
                            onClick = { actions.selectEvent(event) },
                        )
                    }
                }
            }
            item(key = "bottom-space") { Box(Modifier.padding(bottom = Dimens.SpacingXxxl)) }
        }

        FloatingActionButton(
            onClick = actions.create,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Dimens.SpacingXl),
        ) {
            Icon(KeepsakeIcons.Add, contentDescription = "Create an event")
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(Dimens.SpacingXl),
        )
    }

    if (filtersOpen) {
        TimelineFilterSheet(state, actions, onDismiss = { filtersOpen = false })
    }
    if (settingsOpen) {
        TimelineSettingsSheet(state, actions, onDismiss = { settingsOpen = false })
    }
    if (state.selected != null) {
        TimelineDetailSheet(state, actions, zone = state.zone)
    }
    state.editor?.let { editor ->
        TimelineEditorSheet(editor, state.documents, actions)
    }
}

@Composable
private fun MonthNavigator(state: TimelineUiState, actions: TimelineActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { actions.setMonth(state.month.minusMonths(1)) }) {
            Icon(KeepsakeIcons.Previous, contentDescription = "Previous month")
        }
        Text(
            text = TimelineFormat.monthLabel(state.month),
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = { actions.setMonth(state.month.plusMonths(1)) }) {
            Icon(KeepsakeIcons.Next, contentDescription = "Next month")
        }
    }
}

@Composable
private fun TimelineWindowChips(
    state: TimelineUiState,
    actions: TimelineActions,
    onOpenFilters: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WINDOW_CHIPS.forEach { (window, label) ->
            KeepsakeFilterChip(
                label = label,
                selected = state.window == window && state.selectedDate == null,
                onClick = { actions.setWindow(window) },
            )
        }
        KeepsakeFilterChip(
            label = if (state.hasActiveFilters) "Filters (${state.activeFilterCount})" else "Filters",
            selected = state.hasActiveFilters,
            onClick = onOpenFilters,
        )
        if (state.selectedDate != null) {
            TextButton(onClick = actions.showMonth) { Text("Show month") }
        }
    }
}

@Composable
private fun TimelineDateHeader(section: TimelineSection, state: TimelineUiState) {
    KeepsakeSectionHeader(
        title = TimelineFormat.dayHeader(section.date, state.today),
        trailing = if (section.events.size == 1) "1 event" else "${section.events.size} events",
    )
}

@Composable
private fun TimelineOverviewRow(state: TimelineUiState, evaluator: DeadlineEvaluator) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        OverviewStat("Today", state.overview.today, Modifier.weight(1f))
        OverviewStat(
            "Overdue",
            state.overview.overdue,
            Modifier.weight(1f),
            alert = state.overview.overdue > 0,
        )
        OverviewStat("Due soon", state.overview.upcoming, Modifier.weight(1f))
    }
    state.overview.next?.let { next ->
        Text(
            text = "Next: ${next.title}, ${TimelineFormat.dateLabel(next, state.zone)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Dimens.SpacingXs),
        )
    }
}

@Composable
private fun OverviewStat(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    alert: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(Dimens.SpacingMd)) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimelineEmptyState(
    state: TimelineUiState,
    onCreate: () -> Unit,
    onClearFilters: () -> Unit,
    onShowMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.hasNoEvents -> KeepsakeEmptyState(
            title = "No events yet",
            hint = "Dates found in your documents appear here. You can also add an event yourself.",
            icon = KeepsakeIcons.Calendar,
            actionLabel = "Create an event",
            onAction = onCreate,
            modifier = modifier,
        )
        state.selectedDate != null -> KeepsakeEmptyState(
            title = "Nothing on this day",
            hint = "Pick another date or create an event for it.",
            icon = KeepsakeIcons.Calendar,
            actionLabel = "Show the month",
            onAction = onShowMonth,
            modifier = modifier,
        )
        else -> KeepsakeEmptyState(
            title = "No events match",
            hint = "Try another period, category or review state.",
            icon = KeepsakeIcons.Filter,
            actionLabel = "Clear filters",
            onAction = onClearFilters,
            modifier = modifier,
        )
    }
}

const val TIMELINE_LIST = "timeline-list"

private val WINDOW_CHIPS = listOf(
    TimelineWindow.TODAY to "Today",
    TimelineWindow.UPCOMING to "Upcoming",
    TimelineWindow.THIS_MONTH to "This month",
    TimelineWindow.OVERDUE to "Overdue",
    TimelineWindow.ALL to "All",
)

private val TimelineUiState.hasActiveFilters: Boolean
    get() = categories.isNotEmpty() || verification.isNotEmpty() ||
        documentId != null || includeCompleted

private val TimelineUiState.activeFilterCount: Int
    get() = listOfNotNull(
        categories.takeIf { it.isNotEmpty() }?.let { 1 },
        verification.takeIf { it.isNotEmpty() }?.let { 1 },
        documentId?.let { 1 },
        includeCompleted.takeIf { it }?.let { 1 },
    ).size

