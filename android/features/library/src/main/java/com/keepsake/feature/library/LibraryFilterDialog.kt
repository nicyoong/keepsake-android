package com.keepsake.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.domain.library.LibraryFilter

/** Composable filters. Every value is caller owned; the dialog only displays it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryFilterDialog(
    filter: LibraryFilter,
    onTypeChange: (DocType?) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.SpacingLg),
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) =
    KeepsakeFilterChip(label = label, selected = selected, onClick = onClick)
