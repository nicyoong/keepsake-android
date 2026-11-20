package com.keepsake.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.library.LibrarySort
import com.keepsake.core.ui.components.KeepsakeConfirmationDialog
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeSearchBar

/** The library destination. Every value comes from [LibraryUiState]. */
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onOpenDocument: (String) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onSearchChange: (String) -> Unit = {},
    onTypeChange: (DocType?) -> Unit = {},
    onStatusChange: (IngestState?) -> Unit = {},
    onDateChange: (LibraryDateRange) -> Unit = {},
    onViewModeChange: (LibraryViewMode) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onSortChange: (LibrarySort) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    onImport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var searchOpen by rememberSaveable { mutableStateOf(state.query.trimmedSearch.isNotEmpty()) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        LibraryHeader(
            totalCount = state.totalCount,
            viewMode = state.viewMode,
            isSearchOpen = searchOpen,
            onToggleSearch = { searchOpen = !searchOpen },
            onToggleViewMode = { onViewModeChange(state.viewMode.toggled()) },
            onOpenFilters = { filtersOpen = true },
            onImport = onImport,
        )
        if (searchOpen) {
            KeepsakeSearchBar(
                query = state.query.search,
                onQueryChange = onSearchChange,
                onClear = { onSearchChange("") },
            )
        }
        LibraryCategoryRow(state.query.filter.type, onTypeChange)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibrarySortMenu(state.query.sort, onSortChange)
            if (state.hasFilters) {
                TextButton(onClick = onClearFilters) { Text("Clear filters") }
            }
        }
        if (state.isSelectionMode) {
            LibrarySelectionBar(
                count = state.selectedIds.size,
                onClear = onClearSelection,
                onDelete = { confirmDelete = true },
            )
        }
        Box(Modifier.weight(1f)) {
            when {
                state.isLoading -> KeepsakeLoadingIndicator(Modifier.align(Alignment.Center))
                state.errorMessage != null -> KeepsakeErrorState(
                    message = state.errorMessage,
                    modifier = Modifier.align(Alignment.Center),
                    retryLabel = "Try again",
                    onRetry = onRetry,
                )
                state.isEmpty -> LibraryEmptyState(state.emptyReason, onClearFilters)
                else -> LibraryDocuments(
                    state = state,
                    onOpenDocument = onOpenDocument,
                    onToggleSelection = onToggleSelection,
                )
            }
        }
        if (state.canLoadMore) {
            TextButton(
                onClick = onLoadMore,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Load more")
            }
        }
    }

    if (filtersOpen) {
        LibraryFilterDialog(
            filter = state.query.filter,
            onTypeChange = onTypeChange,
            onStatusChange = onStatusChange,
            onDateChange = onDateChange,
            onClearAll = onClearFilters,
            onDismiss = { filtersOpen = false },
        )
    }
    if (confirmDelete) {
        KeepsakeConfirmationDialog(
            title = "Delete documents",
            message = "Remove ${state.selectedIds.size} selected documents from the library?",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDeleteSelected()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun LibraryDocuments(
    state: LibraryUiState,
    onOpenDocument: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
) {
    val onClick: (Document) -> Unit = { document ->
        if (state.isSelectionMode) {
            onToggleSelection(document.id)
        } else {
            onOpenDocument(document.id)
        }
    }
    if (state.viewMode == LibraryViewMode.LIST) {
        LibraryDocumentList(
            state.documents,
            state.selectedIds,
            onClick,
            onLongClick = { onToggleSelection(it.id) },
        )
    } else {
        LibraryDocumentGrid(
            state.documents,
            state.selectedIds,
            onClick,
            onLongClick = { onToggleSelection(it.id) },
        )
    }
}

private fun LibraryViewMode.toggled(): LibraryViewMode =
    if (this == LibraryViewMode.LIST) LibraryViewMode.GRID else LibraryViewMode.LIST
