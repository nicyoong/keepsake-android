package com.keepsake.feature.answer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keepsake.core.model.Document
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.assistant.AiProcessingPolicy

/** Privacy controls for remote processing, provider, retention and excluded documents. */
@Composable
fun AssistantSettingsPanel(
    policy: AiProcessingPolicy,
    documents: List<Document>,
    onRemoteChange: (Boolean) -> Unit,
    onProviderChange: (String) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onToggleExcluded: (String) -> Unit,
    onClose: () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = Dimens.ElevationLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Privacy and AI settings", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Close") }
            }
            Text(policy.disclosure, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Allow remote processing")
                    Text("Off keeps answers on this device.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = policy.allowRemoteProcessing, onCheckedChange = onRemoteChange)
            }
            OutlinedTextField(policy.providerId, onProviderChange, label = { Text("Provider id") }, enabled = policy.allowRemoteProcessing, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Keep conversations for ${policy.retentionDays} days", modifier = Modifier.weight(1f))
                TextButton(onClick = { onRetentionChange(policy.retentionDays + 7) }) { Text("+7 days") }
            }
            Text("Excluded documents", style = MaterialTheme.typography.titleMedium)
            if (documents.isEmpty()) Text("No documents available to exclude.")
            LazyColumn(Modifier.heightIn(max = 180.dp)) {
                items(documents, key = { it.id }) { document ->
                    Row(Modifier.fillMaxWidth().clickable { onToggleExcluded(document.id) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = document.id in policy.excludedDocumentIds, onCheckedChange = { onToggleExcluded(document.id) })
                        Text(document.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
