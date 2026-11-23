package com.keepsake.feature.timeline

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventCategory

/** Category, review state, document and completion filters, all applied in SQL. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineFilterSheet(
    state: TimelineUiState,
    actions: TimelineActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        ) {
            Text(text = "Filter the timeline", style = MaterialTheme.typography.titleLarge)

            KeepsakeSectionHeader(title = "Category")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                EventCategory.entries.forEach { category ->
                    KeepsakeFilterChip(
                        label = category.label,
                        selected = category in state.categories,
                        onClick = { actions.toggleCategory(category) },
                    )
                }
            }

            KeepsakeSectionHeader(title = "Review state")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
            ) {
                listOf(
                    ReviewStatus.MACHINE to "Extracted",
                    ReviewStatus.CONFIRMED to "Confirmed",
                    ReviewStatus.EDITED to "Edited",
                    ReviewStatus.UNCERTAIN to "Uncertain",
                ).forEach { (status, label) ->
                    KeepsakeFilterChip(
                        label = label,
                        selected = status in state.verification,
                        onClick = { actions.toggleVerification(status) },
                    )
                }
            }

            if (state.documents.isNotEmpty()) {
                KeepsakeSectionHeader(title = "Source document")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
                ) {
                    state.documents.take(MAX_DOCUMENTS).forEach { document ->
                        KeepsakeFilterChip(
                            label = document.title,
                            selected = state.documentId == document.id,
                            onClick = {
                                actions.selectDocument(
                                    document.id.takeUnless { state.documentId == document.id },
                                )
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.SpacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Show completed events",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = state.includeCompleted, onCheckedChange = { actions.toggleCompleted() })
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.SpacingXl),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = actions.clearFilters) { Text("Clear filters") }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}

private const val MAX_DOCUMENTS = 20
