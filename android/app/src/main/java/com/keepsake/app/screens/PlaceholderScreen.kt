package com.keepsake.app.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeEmptyState

/**
 * Shared honest layout for a destination whose feature has not been built yet.
 * It states the purpose and renders an empty state, never sample data.
 */
@Composable
fun PlaceholderScreen(
    icon: ImageVector,
    summary: String,
    detail: String,
    emptyTitle: String,
    emptyHint: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            Text(
                text = summary,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        KeepsakeEmptyState(title = emptyTitle, hint = emptyHint, icon = icon)
    }
}
