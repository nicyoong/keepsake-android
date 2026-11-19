package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons

/**
 * The capture entry points. Import and capture have no feature yet, so they are
 * disabled and labelled instead of silently doing nothing.
 */
@Composable
fun HomeQuickActions(onSearch: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
    ) {
        QuickActionTile(
            icon = KeepsakeIcons.Document,
            title = "Import",
            enabled = false,
            onClick = {},
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = KeepsakeIcons.Camera,
            title = "Capture",
            enabled = false,
            onClick = {},
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = KeepsakeIcons.Search,
            title = "Search",
            enabled = true,
            onClick = onSearch,
            modifier = Modifier.weight(1f),
        )
    }
}
