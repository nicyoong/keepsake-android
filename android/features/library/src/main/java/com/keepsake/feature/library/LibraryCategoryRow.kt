package com.keepsake.feature.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.model.DocType
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip

/**
 * Quick type filters. [DocType] is the only category in the schema, so these chips
 * are a shortcut for the same type filter the filter dialog exposes.
 */
@Composable
internal fun LibraryCategoryRow(
    selected: DocType?,
    onSelect: (DocType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        KeepsakeFilterChip(
            label = "All",
            selected = selected == null,
            onClick = { onSelect(null) },
        )
        DocType.entries.forEach { type ->
            KeepsakeFilterChip(
                label = docTypeLabel(type),
                selected = selected == type,
                onClick = { onSelect(type) },
            )
        }
    }
}
