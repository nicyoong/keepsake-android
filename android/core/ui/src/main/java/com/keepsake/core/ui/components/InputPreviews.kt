package com.keepsake.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Inputs Light", showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun PreviewInputsLight() {
    PreviewFrame(dark = false) {
        KeepsakeSearchBar(query = "retirement", onQueryChange = {}, onClear = {})
        KeepsakeTextField(
            value = "Personal",
            onValueChange = {},
            label = "Collection",
            helperText = "A short helper line.",
        )
        KeepsakeTextField(
            value = "",
            onValueChange = {},
            label = "Required field",
            error = "This field is required.",
        )
        KeepsakeFilterChip(label = "PDF", selected = true, onClick = {})
        KeepsakeDropdown(
            value = "PDF",
            options = listOf("PDF", "Markdown"),
            onSelect = {},
            label = "Document type",
        )
    }
}

@Preview(name = "Inputs Dark", showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun PreviewInputsDark() {
    PreviewFrame(dark = true) {
        KeepsakeSearchBar(query = "", onQueryChange = {})
        KeepsakeTextField(value = "", onValueChange = {}, label = "Collection")
        KeepsakeFilterChip(label = "Notes", selected = false, onClick = {})
        KeepsakeDropdown(
            value = "Markdown",
            options = listOf("PDF", "Markdown"),
            onSelect = {},
        )
    }
}
