package com.keepsake.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Content Light", showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun PreviewContentLight() {
    PreviewFrame(dark = false) {
        KeepsakeDocumentItem(
            title = "Annual report 2026",
            metadata = "PDF, 12 pages, 2 MB",
            onClick = {},
            trailing = { KeepsakeStatusIndicator("Ready", tone = KeepsakeStatusTone.Success) },
        )
        KeepsakeDocumentItem(
            title = "Meeting notes",
            metadata = "Markdown, 3 pages",
            onClick = {},
            selected = true,
        )
        KeepsakeDocumentThumbnail()
        KeepsakeMetadataRow(label = "Created", value = "Nov 19, 2026")
        KeepsakeTag("Personal")
        KeepsakeTag("Finance", tone = KeepsakeTagTone.Accent)
        KeepsakeStatusIndicator("Indexed", tone = KeepsakeStatusTone.Success)
    }
}

@Preview(name = "Content Dark", showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun PreviewContentDark() {
    PreviewFrame(dark = true) {
        KeepsakeDocumentItem(
            title = "Annual report 2026",
            metadata = "PDF, 12 pages, 2 MB",
            onClick = {},
        )
        KeepsakeDocumentThumbnail(selected = true)
        KeepsakeMetadataRow(label = "Source", value = "Local import")
        KeepsakeTag("Review", tone = KeepsakeTagTone.Warning)
        KeepsakeStatusIndicator("Processing", tone = KeepsakeStatusTone.Warning)
    }
}
