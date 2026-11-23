package com.keepsake.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeMetadataRow
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.core.ui.components.KeepsakeTag
import com.keepsake.core.ui.components.KeepsakeTagTone
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.Reminder
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Details of one event: its source evidence, reminders and the actions on it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineDetailSheet(
    state: TimelineUiState,
    actions: TimelineActions,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    val event = state.selected ?: return
    ModalBottomSheet(
        onDismissRequest = { actions.selectEvent(null) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
        ) {
            Text(text = event.title, style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                KeepsakeTag(
                    label = event.category.label,
                    tone = if (event.category.deadline) KeepsakeTagTone.Accent else KeepsakeTagTone.Neutral,
                )
                KeepsakeTag(
                    label = when (event.verification) {
                        ReviewStatus.CONFIRMED -> "Confirmed"
                        ReviewStatus.EDITED -> "Edited"
                        ReviewStatus.REJECTED -> "Rejected"
                        ReviewStatus.UNCERTAIN -> "Uncertain"
                        ReviewStatus.MACHINE -> "Extracted"
                    },
                    tone = if (event.needsReview) KeepsakeTagTone.Warning else KeepsakeTagTone.Neutral,
                )
            }
            if (event.needsReview) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "This date was read automatically with low confidence. " +
                            "Confirm it, edit it, or reject it before relying on a reminder.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(Dimens.SpacingMd),
                    )
                }
            }
            KeepsakeMetadataRow(
                label = "Date",
                value = listOfNotNull(
                    TimelineFormat.dateLabel(event, zone),
                    TimelineFormat.time(event, zone),
                ).joinToString(", "),
            )
            event.description?.let { KeepsakeMetadataRow(label = "Details", value = it) }

            KeepsakeSectionHeader(title = "Evidence")
            if (event.sources.isEmpty()) {
                Text(
                    text = "This event was created by you and has no source document.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            event.sources.forEach { source ->
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(
                        modifier = Modifier.padding(Dimens.SpacingMd),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
                    ) {
                        Text(
                            text = source.documentTitle ?: "Source document",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        source.evidence?.let { evidence ->
                            Text(
                                text = evidence.quote,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            evidence.pageNumber?.let { page ->
                                Text(
                                    text = "Page $page",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = { actions.openDocument(source.documentId) }) {
                            Text("Open source document")
                        }
                    }
                }
            }

            KeepsakeSectionHeader(title = "Reminders")
            if (!state.notificationsAllowed) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Column(modifier = Modifier.padding(Dimens.SpacingMd)) {
                        Text(
                            text = "Notifications are off. Reminders are kept but cannot alert.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = actions.requestNotifications) {
                            Text("Allow notifications")
                        }
                    }
                }
            }
            if (state.selectedReminders.isEmpty()) {
                Text(
                    text = "No reminder is set for this event yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.selectedReminders.forEach { reminder ->
                ReminderRow(
                    reminder = reminder,
                    zone = zone,
                    onToggle = { enabled -> actions.setReminderEnabled(reminder, enabled) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.SpacingXl),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                if (!event.userCreated && event.verification == ReviewStatus.MACHINE) {
                    Button(onClick = actions.confirm) { Text("Confirm") }
                }
                TextButton(onClick = actions.edit) { Text("Edit") }
                if (event.isCompleted) {
                    TextButton(onClick = actions.reopen) { Text("Reopen") }
                } else {
                    TextButton(onClick = actions.complete) { Text("Mark complete") }
                }
                TextButton(onClick = actions.dismiss) { Text("Dismiss") }
                if (!event.userCreated) {
                    TextButton(onClick = actions.reject) { Text("Reject") }
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: Reminder,
    zone: ZoneId,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reminder.triggerAt.atZone(zone).format(
                    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = when {
                    reminder.failureReason != null -> "Delivery failed: ${reminder.failureReason}"
                    reminder.state == com.keepsake.domain.timeline.ReminderState.DELIVERED -> "Delivered"
                    reminder.enabled -> "Reminder on"
                    else -> "Reminder off"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = reminder.enabled, onCheckedChange = onToggle)
    }
}
