package com.keepsake.feature.answer
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

/** Binds the assistant view model, network state and citation navigation to the screen. */
@Composable
fun AssistantEntry(
    onOpenDocument: (documentId: String, page: Int?, chunkId: String?, highlight: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isOnline by produceState(initialValue = isOnline(context)) {
        while (true) { value = isOnline(context); delay(2000) }
    }
    LaunchedEffect(viewModel, onOpenDocument) {
        viewModel.events.collect { event ->
            when (event) {
                is AssistantUiEvent.OpenDocument -> onOpenDocument(event.documentId, event.page, null, event.snippet)
            }
        }
    }
    AssistantScreen(
        state = state,
        isOnline = isOnline,
        onInputChange = viewModel::setInput,
        onSend = { viewModel.send() },
        onCancel = viewModel::cancel,
        onRetry = viewModel::retry,
        onNewConversation = viewModel::newConversation,
        onToggleConversations = viewModel::toggleConversations,
        onToggleSettings = viewModel::toggleSettings,
        onSelectConversation = viewModel::selectConversation,
        onDeleteConversation = viewModel::deleteConversation,
        onRenameConversation = viewModel::renameConversation,
        onClearContext = viewModel::clearContext,
        onCitation = viewModel::openCitation,
        onDismissCitation = viewModel::dismissCitation,
        onOpenDocument = viewModel::openCitedDocument,
        onSuggestion = viewModel::sendSuggestion,
        onFeedback = viewModel::submitFeedback,
        onDismissError = viewModel::dismissError,
        onRemoteChange = viewModel::setRemoteProcessing,
        onProviderChange = viewModel::setProviderId,
        onRetentionChange = viewModel::setRetentionDays,
        onToggleExcluded = viewModel::toggleExcludedDocument,
        modifier = modifier,
    )
}
private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
