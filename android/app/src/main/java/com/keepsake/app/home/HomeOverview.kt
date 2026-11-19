package com.keepsake.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes
import com.keepsake.core.ui.components.KeepsakeSectionHeader

/** Counters read straight from state, so a new archive shows neutral zeros. */
@Composable
fun HomeOverview(state: HomeUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        KeepsakeSectionHeader(title = "Overview")
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd)) {
            OverviewStat("Saved documents", state.documentsSaved, Modifier.weight(1f))
            OverviewStat("Recently processed", state.recentlyProcessed, Modifier.weight(1f))
            OverviewStat("Upcoming events", state.upcomingEvents.size, Modifier.weight(1f))
        }
    }
}

@Composable
private fun OverviewStat(label: String, value: Int, modifier: Modifier) {
    Surface(
        modifier = modifier.heightIn(min = 88.dp),
        shape = KeepsakeShapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(Dimens.SpacingMd), Arrangement.spacedBy(Dimens.SpacingXs)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
