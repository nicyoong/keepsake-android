package com.keepsake.feature.answer
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens

/** Input row plus streaming status, provisional answer and retryable error states. */
@Composable
fun AssistantComposer(
    state: AssistantUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
        if (state.isStreaming) {
            Text(state.retrievalStatus ?: "Working on your answer", style = MaterialTheme.typography.labelMedium)
            if (state.streamingProvisional) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.fillMaxWidth().padding(Dimens.SpacingMd), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                        Text("Provisional answer. Evidence validation is still running.", style = MaterialTheme.typography.labelMedium)
                        Text(assistantMarkdown(state.streamingText), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        state.errorMessage?.let { message ->
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().padding(Dimens.SpacingMd), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                    if (state.canRetry) TextButton(onClick = onRetry) { Text("Retry") }
                    TextButton(onClick = onDismissError) { Text("Dismiss") }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            OutlinedTextField(
                value = state.input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask about your documents") },
                maxLines = 4,
                enabled = !state.isStreaming,
            )
            if (state.isStreaming) Button(onClick = onCancel) { Text("Cancel") }
            else Button(onClick = onSend, enabled = state.canSend) { Text("Send") }
        }
    }
}
