package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeSectionHeader

/**
 * Recent document activity. Nothing is fabricated: the list is only rendered
 * from state, and this milestone supplies an empty list.
 */
@Composable
fun HomeActivitySection(state: HomeUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        KeepsakeSectionHeader(title = "Recent activity")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = KeepsakeShapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            if (state.hasRecentActivity) {
                Column(
                    modifier = Modifier.padding(Dimens.SpacingLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
                ) {
                    state.recentActivity.forEach { activity ->
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                            Text(activity.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                activity.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                KeepsakeEmptyState(
                    title = "No activity yet",
                    hint = "Imported and captured documents will appear here.",
                )
            }
        }
    }
}
