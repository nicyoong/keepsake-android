package com.keepsake.feature.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.core.database.SyncConflictEntity

/** Status card and the explicit choice for every open conflict. */
@Composable
fun SyncScreen(
    modifier: Modifier = Modifier,
    viewModel: SyncViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SyncContent(state, viewModel::syncNow, viewModel::keepLocal, viewModel::keepServer, modifier)
}

@Composable
internal fun SyncContent(
    state: SyncUiState,
    onSync: () -> Unit,
    onKeepLocal: (String) -> Unit,
    onKeepServer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Sync", style = MaterialTheme.typography.headlineSmall)
        Text(state.status.state, style = MaterialTheme.typography.titleMedium)
        Text("Pending operations: ${state.status.pendingOperations}")
        Text("Conflicts: ${state.status.openConflicts}")
        state.status.lastSuccessAt?.let { Text("Last success: $it") }
        state.status.errorCategory?.let { Text("Last error: $it") }
        Button(onClick = onSync) { Text("Sync now") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.conflicts, key = { it.id }) { conflict ->
                ConflictCard(conflict, onKeepLocal, onKeepServer)
            }
        }
    }
}

@Composable
private fun ConflictCard(
    conflict: SyncConflictEntity,
    onKeepLocal: (String) -> Unit,
    onKeepServer: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${conflict.resourceType} ${conflict.resourceId}", style = MaterialTheme.typography.titleSmall)
            Text("Local", style = MaterialTheme.typography.labelMedium)
            Text(conflict.localPayload, fontFamily = FontFamily.Monospace)
            Text("Server", style = MaterialTheme.typography.labelMedium)
            Text(conflict.serverPayload, fontFamily = FontFamily.Monospace)
            Text("Changed: ${conflict.changedFields}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onKeepLocal(conflict.id) }) { Text("Keep local") }
                OutlinedButton(onClick = { onKeepServer(conflict.id) }) { Text("Keep server") }
            }
        }
    }
}
