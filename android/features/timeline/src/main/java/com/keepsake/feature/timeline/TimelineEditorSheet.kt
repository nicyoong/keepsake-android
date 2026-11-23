package com.keepsake.feature.timeline

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.core.ui.components.KeepsakeTextField
import com.keepsake.domain.timeline.EventCategory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Creates and edits a user event, including its date shape and reminder leads. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineEditorSheet(
    editor: EventEditorState,
    documents: List<com.keepsake.domain.timeline.TimelineDocument>,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = actions.cancelEditor,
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
            Text(
                text = if (editor.isNew) "New event" else "Edit event",
                style = MaterialTheme.typography.titleLarge,
            )
            KeepsakeTextField(
                value = editor.title,
                onValueChange = { value -> actions.updateEditor { it.copy(title = value) } },
                label = "Title",
                error = if (editor.title.isBlank()) "A title is required" else null,
            )
            KeepsakeTextField(
                value = editor.description,
                onValueChange = { value -> actions.updateEditor { it.copy(description = value) } },
                label = "Description",
                singleLine = false,
            )

            KeepsakeSectionHeader(title = "Category")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                EventCategory.entries.forEach { category ->
                    KeepsakeFilterChip(
                        label = category.label,
                        selected = editor.category == category,
                        onClick = { actions.updateEditor { it.copy(category = category) } },
                    )
                }
            }

            KeepsakeSectionHeader(title = "Date")
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                actions.updateEditor {
                                    it.copy(date = LocalDate.of(year, month + 1, day))
                                }
                            },
                            editor.date.year,
                            editor.date.monthValue - 1,
                            editor.date.dayOfMonth,
                        ).show()
                    },
                ) {
                    Text(editor.date.format(DateTimeFormatter.ofPattern("d MMM yyyy")))
                }
                Text(
                    text = if (editor.hasTime) "Has a time" else "All day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Switch(
                    checked = editor.hasTime,
                    onCheckedChange = { value -> actions.updateEditor { it.copy(hasTime = value) } },
                )
            }
            if (editor.hasTime) {
                TextButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                actions.updateEditor { it.copy(hour = hour, minute = minute) }
                            },
                            editor.hour,
                            editor.minute,
                            true,
                        ).show()
                    },
                ) {
                    Text("Time: %02d:%02d".format(editor.hour, editor.minute))
                }
            }

            KeepsakeSectionHeader(title = "Remind me before")
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                listOf(1, 7, 14, 30).forEach { days ->
                    KeepsakeFilterChip(
                        label = if (days == 1) "1 day" else "$days days",
                        selected = days in editor.leadDays,
                        onClick = {
                            actions.updateEditor {
                                it.copy(
                                    leadDays = if (days in it.leadDays) {
                                        it.leadDays - days
                                    } else {
                                        it.leadDays + days
                                    },
                                )
                            }
                        },
                    )
                }
            }

            KeepsakeSectionHeader(title = "Source documents")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                documents.forEach { document ->
                    KeepsakeFilterChip(
                        label = document.title,
                        selected = document.id in editor.documentIds,
                        onClick = {
                            actions.updateEditor {
                                it.copy(
                                    documentIds = if (document.id in it.documentIds) {
                                        it.documentIds - document.id
                                    } else {
                                        it.documentIds + document.id
                                    },
                                )
                            }
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.SpacingXl),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm, Alignment.End),
            ) {
                TextButton(onClick = actions.cancelEditor) { Text("Cancel") }
                Button(onClick = actions.saveEditor, enabled = editor.canSave) {
                    Text(if (editor.isNew) "Create" else "Save")
                }
            }
        }
    }
}
