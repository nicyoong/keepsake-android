package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons

/**
 * The capture entry points. Import opens the library import flow; capture has no
 * feature yet, so it is disabled and labelled instead of silently doing nothing.
 */
@Composable
fun HomeQuickActions(
    onSearch: () -> Unit,
    onImport: () -> Unit = {},
    onSync: () -> Unit = {},
    onAutomations: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
    ) {
        QuickActionTile(
            icon = KeepsakeIcons.Document,
            title = "Import",
            enabled = true,
            onClick = onImport,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = KeepsakeIcons.Timeline,
            title = "Automate",
            enabled = true,
            onClick = onAutomations,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = KeepsakeIcons.Search,
            title = "Search",
            enabled = true,
            onClick = onSearch,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = KeepsakeIcons.Library,
            title = "Sync",
            enabled = true,
            onClick = onSync,
            modifier = Modifier.weight(1f),
        )
    }
}
