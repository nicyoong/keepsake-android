package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.keepsake.core.ui.KeepsakeTheme

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun PreviewFoundationLight() {
    KeepsakeTheme(darkTheme = false) {
        Column(Modifier.fillMaxSize()) {
            KeepsakeSectionHeader("Recent", trailing = "All")
            KeepsakeDivider()
            KeepsakeDocumentItem(
                title = "Annual report 2026",
                metadata = "PDF · 12 pages · 2 MB",
            )
            KeepsakeDocumentItem(
                title = "Meeting notes",
                metadata = "MDX · 3 pages · 40 KB",
            )
            KeepsakeStatusIndicator("Indexed", color = MaterialTheme.colorScheme.primary)
            KeepsakeTag("Personal")
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun PreviewFoundationDark() {
    KeepsakeTheme(darkTheme = true) {
        Column(Modifier.fillMaxSize()) {
            KeepsakeSectionHeader("Recent", trailing = "All")
            KeepsakeDivider()
            KeepsakeDocumentItem(
                title = "Annual report 2026",
                metadata = "PDF · 12 pages · 2 MB",
            )
            KeepsakeStatusIndicator("Processing")
        }
    }
}
