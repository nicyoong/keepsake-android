package com.keepsake.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.model.Document
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator

/** The library destination. Every value comes from [LibraryUiState]. */
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onOpenDocument: (String) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        LibraryHeader(
            totalCount = state.totalCount,
            viewMode = state.viewMode,
            isSearchOpen = false,
            onToggleSearch = {},
            onToggleViewMode = {},
            onOpenFilters = {},
        )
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
