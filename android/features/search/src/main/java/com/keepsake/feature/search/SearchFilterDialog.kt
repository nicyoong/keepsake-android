package com.keepsake.feature.search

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
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchFilter
import com.keepsake.domain.search.SearchFilterOptions

/** Filters pushed into the SQL query. The dialog only displays caller state. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchFilterDialog(
    filter: SearchFilter,
    dateRange: LibraryDateRange,
    options: SearchFilterOptions,
    onToggleType: (DocType) -> Unit,
    onToggleState: (IngestState) -> Unit,
    onToggleCategory: (SearchCategory) -> Unit,
    onDateRangeChange: (LibraryDateRange) -> Unit,
    onTagChange: (String?) -> Unit,
    onPersonChange: (String?) -> Unit,
    onOrganizationChange: (String?) -> Unit,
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
                Text(
                    text = "Search filters",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Section("Document type") {
                    DocType.entries.forEach { type ->
                        Chip(type.name, type in filter.types) { onToggleType(type) }
                    }
                }
                Section("Processing status") {
                    IngestState.entries.forEach { state ->
                        Chip(state.label(), state in filter.states) { onToggleState(state) }
                    }
                }
                Section("Date added") {
                    LibraryDateRange.entries.forEach { range ->
                        Chip(range.label(), dateRange == range) { onDateRangeChange(range) }
                    }
                }
                Section("Content") {
                    SearchCategory.entries.forEach { category ->
                        Chip(category.label(), category in filter.categories) { onToggleCategory(category) }
                    }
                }
                if (options.tags.isNotEmpty()) {
                    Section("Tag") {
                        options.tags.forEach { tag ->
                            Chip(tag.label, filter.tagId == tag.id) {
                                onTagChange(tag.id.takeUnless { filter.tagId == tag.id })
                            }
                        }
                    }
                }
                if (options.people.isNotEmpty()) {
                    Section("Person") {
                        options.people.forEach { person ->
                            Chip(person.label, filter.personEntityId == person.id) {
                                onPersonChange(person.id.takeUnless { filter.personEntityId == person.id })
                            }
                        }
                    }
                }
                if (options.organizations.isNotEmpty()) {
                    Section("Organization") {
                        options.organizations.forEach { organization ->
                            Chip(organization.label, filter.organizationEntityId == organization.id) {
                                onOrganizationChange(
                                    organization.id.takeUnless {
                                        filter.organizationEntityId == organization.id
                                    },
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onClearAll) { Text("Clear all") }
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
        content()
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) =
    KeepsakeFilterChip(label = label, selected = selected, onClick = onClick)

private fun LibraryDateRange.label(): String = when (this) {
    LibraryDateRange.ANY -> "Any time"
    LibraryDateRange.LAST_WEEK -> "Last 7 days"
    LibraryDateRange.LAST_MONTH -> "Last 30 days"
    LibraryDateRange.LAST_YEAR -> "Last year"
}

private fun SearchCategory.label(): String = when (this) {
    SearchCategory.TEXT -> "Document text"
    SearchCategory.METADATA -> "Metadata"
    SearchCategory.TITLE -> "Title"
    SearchCategory.FILENAME -> "File name"
}
