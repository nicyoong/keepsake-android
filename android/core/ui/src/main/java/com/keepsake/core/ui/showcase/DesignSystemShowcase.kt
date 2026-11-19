package com.keepsake.core.ui.showcase

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.core.ui.components.KeepsakeConfirmationDialog
import com.keepsake.core.ui.components.KeepsakeDivider
import com.keepsake.core.ui.components.KeepsakeDocumentItem
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeMetadataRow
import com.keepsake.core.ui.components.KeepsakeSearchBar
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.core.ui.components.KeepsakeTag

/**
 * Developer-only showcase screen. It renders every design system component
 * in both themes so the visual identity can be verified at a glance.
 */
@Composable
fun DesignSystemShowcase(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false,
) {
    KeepsakeTheme(darkTheme = darkTheme) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(Dimens.ScreenPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Design system",
                style = MaterialTheme.typography.headlineSmall,
            )
            KeepsakeDivider()

            KeepsakeSectionHeader("Typography")
            Text(text = "Display 28", style = MaterialTheme.typography.displaySmall)
            Text(text = "Headline 22", style = MaterialTheme.typography.headlineSmall)
            Text(text = "Title 18", style = MaterialTheme.typography.titleLarge)
            Text(text = "Body 16", style = MaterialTheme.typography.bodyLarge)
            Text(text = "Label 14", style = MaterialTheme.typography.labelLarge)
            Text(text = "Caption 12", style = MaterialTheme.typography.bodySmall)
            KeepsakeDivider()

            KeepsakeSectionHeader("Search")
            KeepsakeSearchBar(query = "", onQueryChange = {})
            KeepsakeDivider()

            KeepsakeSectionHeader("Documents")
            KeepsakeDocumentItem(
                title = "Annual report 2026",
                metadata = "PDF · 12 pages · 2 MB",
            )
            KeepsakeDocumentItem(
                title = "Meeting notes",
                metadata = "MDX · 3 pages · 40 KB",
            )
            KeepsakeDivider()

            KeepsakeSectionHeader("Metadata and tags")
            KeepsakeMetadataRow(label = "Created", value = "Nov 19, 2026")
            KeepsakeMetadataRow(label = "Source", value = "Local import")
            KeepsakeFilterChip(label = "All", selected = true, onClick = {})
            KeepsakeFilterChip(label = "PDF", selected = false, onClick = {})
            KeepsakeTag("Personal")
            KeepsakeTag("Work", semantic = true)
            KeepsakeDivider()

            KeepsakeSectionHeader("States")
            KeepsakeEmptyState(title = "No documents yet", hint = "Import a document to begin.")
            KeepsakeDivider()
            KeepsakeErrorState(message = "Could not load documents", retryLabel = "Retry")
            KeepsakeDivider()
            KeepsakeLoadingIndicator(label = "Loading")
            KeepsakeDivider()

            KeepsakeConfirmationDialog(
                title = "Delete document",
                message = "This cannot be undone.",
                confirmLabel = "Delete",
                dismissLabel = "Cancel",
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}
