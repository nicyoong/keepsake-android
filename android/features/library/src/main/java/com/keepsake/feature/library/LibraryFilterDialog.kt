package com.keepsake.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.library.LibraryFilter

/** Composable filters. Every value is caller owned; the dialog only displays it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryFilterDialog(
    filter: LibraryFilter,
    onTypeChange: (DocType?) -> Unit,
    onStatusChange: (IngestState?) -> Unit,
    onDateChange: (LibraryDateRange) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.SpacingLg),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
            ) {
                Text("Filter", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() })
                Text("Document type", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                    Chip("All", filter.type == null) { onTypeChange(null) }
                    DocType.entries.forEach { type ->
                        Chip(docTypeLabel(type), filter.type == type) { onTypeChange(type) }
                    }
                }
                Text("Processing status", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                    Chip("All", filter.state == null) { onStatusChange(null) }
                    IngestState.entries.forEach { state ->
                        Chip(ingestStateLabel(state), filter.state == state) {
                            onStatusChange(state)
                        }
                    }
                }
                Text("Date added", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                    LibraryDateRange.entries.forEach { range ->
                        Chip(dateRangeLabel(range), filter.dateRange == range) {
                            onDateChange(range)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClearAll) { Text("Clear all") }
                    TextButton(onDismiss) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) =
    KeepsakeFilterChip(label = label, selected = selected, onClick = onClick)

private fun dateRangeLabel(range: LibraryDateRange): String = when (range) {
    LibraryDateRange.ANY -> "Any time"
    LibraryDateRange.LAST_WEEK -> "Last 7 days"
    LibraryDateRange.LAST_MONTH -> "Last 30 days"
    LibraryDateRange.LAST_YEAR -> "Last year"
}
