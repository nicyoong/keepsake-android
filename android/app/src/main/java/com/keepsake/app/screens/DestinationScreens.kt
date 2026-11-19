package com.keepsake.app.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.KeepsakeIcons

/** Destination screens exist as honest structure until their milestone lands. */
@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        icon = KeepsakeIcons.Library,
        summary = "Saved knowledge lives here.",
        detail = "Documents you import or capture become a searchable library.",
        emptyTitle = "Your library is empty",
        emptyHint = "Imported and captured documents will appear here.",
        modifier = modifier,
    )
}

@Composable
fun SearchScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        icon = KeepsakeIcons.Search,
        summary = "Find anything you kept.",
        detail = "Search by phrase, person, or date once documents are indexed.",
        emptyTitle = "Nothing to search yet",
        emptyHint = "Indexed documents will make search results possible.",
        modifier = modifier,
    )
}

