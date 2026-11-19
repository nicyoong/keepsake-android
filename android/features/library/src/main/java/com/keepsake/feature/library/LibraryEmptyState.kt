package com.keepsake.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.components.KeepsakeEmptyState

/** The empty message that matches why the library shows nothing. */
@Composable
internal fun LibraryEmptyState(
    reason: LibraryEmptyReason,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (reason) {
        LibraryEmptyReason.NONE -> Unit
        LibraryEmptyReason.NO_DOCUMENTS -> KeepsakeEmptyState(
            title = "Your library is empty",
            hint = "Importing documents arrives in the next milestone. Nothing is stored yet.",
            icon = KeepsakeIcons.Library,
            modifier = modifier,
        )
        LibraryEmptyReason.EMPTY_CATEGORY -> KeepsakeEmptyState(
            title = "Nothing in this category",
            hint = "No stored document has this type.",
            icon = KeepsakeIcons.Library,
            actionLabel = "Clear filters",
            onAction = onClearFilters,
            modifier = modifier,
        )
        LibraryEmptyReason.NO_MATCHES -> KeepsakeEmptyState(
            title = "No documents match",
            hint = "Try another search or clear the filters.",
            icon = KeepsakeIcons.Search,
            actionLabel = "Clear filters",
            onAction = onClearFilters,
            modifier = modifier,
        )
    }
}
