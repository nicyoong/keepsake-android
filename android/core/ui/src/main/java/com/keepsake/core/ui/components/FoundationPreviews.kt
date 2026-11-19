package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.keepsake.core.ui.KeepsakeTheme

@Preview(name = "Foundation Light", showBackground = true, widthDp = 400, heightDp = 760)
@Composable
private fun PreviewFoundationLight() {
    PreviewFrame(dark = false) {
        KeepsakeTopBar(title = "Keepsake", subtitle = "Design system")
        KeepsakeSectionHeader("Recent", trailing = "All", onTrailingClick = {})
        KeepsakeDivider()
        KeepsakeBottomNavigation(
            destinations = KeepsakeDestinations.primary,
            selectedIndex = 1,
            onSelected = {},
        )
    }
}

@Preview(name = "Foundation Dark", showBackground = true, widthDp = 400, heightDp = 760)
@Composable
private fun PreviewFoundationDark() {
    PreviewFrame(dark = true) {
        KeepsakeTopBar(title = "Keepsake", subtitle = "Design system")
        KeepsakeSectionHeader("Recent", trailing = "All", onTrailingClick = {})
        KeepsakeDivider()
        KeepsakeBottomNavigation(
            destinations = KeepsakeDestinations.primary,
            selectedIndex = 1,
            onSelected = {},
        )
    }
}

@Preview(name = "Scaffold", showBackground = true, widthDp = 400, heightDp = 600)
@Composable
private fun PreviewScaffold() {
    KeepsakeTheme(darkTheme = false) {
        KeepsakeScaffold(
            topBar = { KeepsakeTopBar(title = "Library") },
            bottomBar = {
                KeepsakeBottomNavigation(
                    destinations = KeepsakeDestinations.primary,
                    selectedIndex = 1,
                    onSelected = {},
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding)) {
                KeepsakeSectionHeader("Documents")
                KeepsakeDocumentItem(title = "Annual report", metadata = "PDF, 12 pages")
            }
        }
    }
}
