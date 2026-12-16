package com.keepsake.feature.answer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.assistant.CitationRef
import com.keepsake.domain.assistant.FeedbackRating

/** The assistant destination. Every value comes from [AssistantUiState]. */
@Composable
fun AssistantScreen(
    state: AssistantUiState,
    isOnline: Boolean,
    onInputChange: (String) -> Unit = {}, onSend: () -> Unit = {}, onCancel: () -> Unit = {}, onRetry: () -> Unit = {},
    onNewConversation: () -> Unit = {}, onToggleConversations: () -> Unit = {}, onToggleSettings: () -> Unit = {},
    onSelectConversation: (String) -> Unit = {}, onDeleteConversation: (String) -> Unit = {},
    onRenameConversation: (String, String) -> Unit = { _, _ -> }, onClearContext: () -> Unit = {},
    onCitation: (CitationRef) -> Unit = {}, onDismissCitation: () -> Unit = {}, onOpenDocument: () -> Unit = {},
    onSuggestion: (String) -> Unit = {}, onFeedback: (String, FeedbackRating) -> Unit = { _, _ -> }, onDismissError: () -> Unit = {},
    onRemoteChange: (Boolean) -> Unit = {}, onProviderChange: (String) -> Unit = {}, onRetentionChange: (Int) -> Unit = {},
    onToggleExcluded: (String) -> Unit = {}, modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpacingSm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
            Column(Modifier.weight(1f)) { Text("Assistant", style = MaterialTheme.typography.titleLarge); state.activeConversation?.let { Text(it.title, style = MaterialTheme.typography.labelMedium) } }
            TextButton(onClick = onToggleConversations) { Text("Chats") }
            TextButton(onClick = onNewConversation) { Text("New") }
            TextButton(onClick = onToggleSettings) { Text("Settings") }
        }
        if (!isOnline) Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
            Text("You are offline. Saved conversations are available. New cloud-backed retrieval may be unavailable.", modifier = Modifier.fillMaxWidth().padding(Dimens.SpacingSm), style = MaterialTheme.typography.labelMedium)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.isEmpty) Column(Modifier.fillMaxSize().padding(Dimens.ScreenPadding), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Ask about your documents", style = MaterialTheme.typography.titleMedium); Text("Answers cite the stored pages and fields they come from.", style = MaterialTheme.typography.bodySmall)
            } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd)) {
                items(state.messages, key = { it.id }) { message ->
                    AssistantMessageCard(message, onCitation, onSuggestion, onFeedback)
                }
            }
            if (state.showConversations) PanelOverlay {
                AssistantConversationPanel(state.conversations, state.activeConversationId, onSelectConversation, onNewConversation, onDeleteConversation, onRenameConversation, onToggleConversations)
            }
            if (state.showSettings) PanelOverlay {
                AssistantSettingsPanel(state.policy, state.documents, onRemoteChange, onProviderChange, onRetentionChange, onToggleExcluded, onToggleSettings)
            }
            state.selectedCitation?.let { citation -> PanelOverlay { AssistantEvidenceSheet(citation, onDismissCitation, onOpenDocument) } }
        }
        Column(Modifier.fillMaxWidth().padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
            if (state.activeConversationId != null && state.messages.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClearContext) { Text("Clear context") }
            }
            AssistantComposer(state, onInputChange, onSend, onCancel, onRetry, onDismissError)
        }
    }
}
@Composable
private fun PanelOverlay(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)).padding(Dimens.ScreenPadding), contentAlignment = Alignment.TopCenter) { content() }
}
