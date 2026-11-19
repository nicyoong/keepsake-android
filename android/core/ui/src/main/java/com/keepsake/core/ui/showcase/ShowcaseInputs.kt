package com.keepsake.core.ui.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeDropdown
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeSearchBar
import com.keepsake.core.ui.components.KeepsakeTextField

@Composable
internal fun ShowcaseInputs() {
    SectionDivider()
    SectionLabel("Search and inputs")
    var query by rememberSaveable { mutableStateOf("retirement") }
    KeepsakeSearchBar(
        query = query,
        onQueryChange = { query = it },
        onSearch = {},
        onClear = { query = "" },
    )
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
    var selectedFilter by rememberSaveable { mutableStateOf(0) }
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
        listOf("All", "PDF", "Notes").forEachIndexed { index, label ->
            KeepsakeFilterChip(
                label = label,
                selected = selectedFilter == index,
                onClick = { selectedFilter = index },
            )
        }
    }
    var documentType by rememberSaveable { mutableStateOf("PDF") }
    KeepsakeDropdown(
        value = documentType,
        options = listOf("PDF", "Markdown", "Plain text"),
        onSelect = { documentType = it },
        label = "Document type",
    )
}
