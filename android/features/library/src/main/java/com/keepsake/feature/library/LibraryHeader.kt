package com.keepsake.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.KeepsakeIcons

/** Title, document count and the library actions. */
@Composable
internal fun LibraryHeader(
    totalCount: Int,
    viewMode: LibraryViewMode,
    isSearchOpen: Boolean,
    onToggleSearch: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenFilters: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (totalCount == 1) "1 document" else "$totalCount documents",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onImport) {
            Icon(KeepsakeIcons.Document, "Import documents")
        }
        IconButton(onToggleSearch) {
            Icon(if (isSearchOpen) KeepsakeIcons.Close else KeepsakeIcons.Search,
                if (isSearchOpen) "Close search" else "Search library")
        }
        IconButton(onToggleViewMode) {
            Icon(if (viewMode == LibraryViewMode.LIST) KeepsakeIcons.Grid else KeepsakeIcons.List,
                if (viewMode == LibraryViewMode.LIST) "Show grid" else "Show list")
        }
        IconButton(onOpenFilters) {
            Icon(KeepsakeIcons.Filter, "Filters")
        }
    }
}
