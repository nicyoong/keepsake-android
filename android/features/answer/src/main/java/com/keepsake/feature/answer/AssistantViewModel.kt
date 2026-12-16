package com.keepsake.feature.answer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.assistant.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Owns assistant screen state, conversation persistence and streaming turn events. */
@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val runner: AssistantRunner,
    private val conversations: ConversationManager,
    private val repository: AssistantRepository,
    private val policies: AssistantPolicyRepository,
    private val documents: DocumentRepository,
    private val accountProvider: AssistantAccountProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<AssistantUiEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()
    private var accountId: String = "local"
    private var assistantMessageId: String? = null
    private var lastQuestion: String? = null
    private var activeTurnJob: Job? = null
    init {
        viewModelScope.launch {
            accountId = accountProvider.activeAccountId()
            _uiState.update { it.copy(policy = policies.get(accountId)) }
            repository.purgeExpired(accountId, System.currentTimeMillis(), _uiState.value.policy.retentionDays)
            launch { repository.observeConversations(accountId).collect { list -> _uiState.update { state -> state.copy(conversations = list, activeConversationId = state.activeConversationId?.takeIf { id -> list.any { it.id == id } }) } } }
            launch { _uiState.map { it.activeConversationId }.distinctUntilChanged().flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMessages(accountId, id) }.collect { messages -> _uiState.update { it.copy(messages = messages) } } }
            launch { documents.observeActive().collect { docs -> _uiState.update { it.copy(documents = docs) } } }
        }
    }
    fun setInput(value: String) = _uiState.update { it.copy(input = value.take(INPUT_LIMIT)) }
    fun selectConversation(id: String) = _uiState.update { it.copy(activeConversationId = id, showConversations = false, errorMessage = null) }
    fun newConversation() = viewModelScope.launch {
        val created = conversations.create(accountId)
        _uiState.update { it.copy(activeConversationId = created.id, showConversations = false, errorMessage = null) }
    }
    fun deleteConversation(id: String) = viewModelScope.launch {
        conversations.delete(accountId, id)
        _uiState.update { if (it.activeConversationId == id) it.copy(activeConversationId = null, messages = emptyList()) else it }
    }
    fun renameConversation(id: String, title: String) = viewModelScope.launch { conversations.rename(accountId, id, title) }
    fun clearContext() = _uiState.value.activeConversationId?.let { id ->
        viewModelScope.launch { repository.clearContext(accountId, id, System.currentTimeMillis()) }
    }
    fun toggleConversations() = _uiState.update { it.copy(showConversations = !it.showConversations) }
    fun toggleSettings() = _uiState.update { it.copy(showSettings = !it.showSettings) }
    fun setRemoteProcessing(enabled: Boolean) = updatePolicy { current ->
        current.copy(allowRemoteProcessing = enabled, providerId = if (!enabled) "local" else if (current.providerId == "local") "remote-default" else current.providerId)
    }
    fun setProviderId(value: String) = updatePolicy { current -> current.copy(providerId = value.trim().ifBlank { "local" }.take(60)) }
    fun setRetentionDays(days: Int) = updatePolicy { current -> current.copy(retentionDays = days.coerceIn(0, 3650)) }
    fun toggleExcludedDocument(documentId: String) = updatePolicy { current ->
        current.copy(excludedDocumentIds = if (documentId in current.excludedDocumentIds) current.excludedDocumentIds - documentId else current.excludedDocumentIds + documentId)
    }
    private fun updatePolicy(transform: (AiProcessingPolicy) -> AiProcessingPolicy) {
        val next = transform(_uiState.value.policy)
        _uiState.update { it.copy(policy = next) }
        viewModelScope.launch { policies.save(accountId, next) }
    }
    fun dismissError() = _uiState.update { it.copy(errorMessage = null, canRetry = false) }
    fun openCitation(citation: CitationRef) = _uiState.update { it.copy(selectedCitation = citation) }
    fun dismissCitation() = _uiState.update { it.copy(selectedCitation = null) }
    fun openCitedDocument() {
        val citation = _uiState.value.selectedCitation ?: return
        _uiState.update { it.copy(selectedCitation = null) }
        _events.tryEmit(AssistantUiEvent.OpenDocument(citation.documentId, citation.pageNumber, citation.snippet))
    }
    fun submitFeedback(messageId: String, rating: FeedbackRating) = viewModelScope.launch {
        repository.saveFeedback(accountId, messageId, rating, System.currentTimeMillis())
    }
    fun send(text: String? = null) {
        val question = (text ?: _uiState.value.input).trim()
        if (question.isBlank() || _uiState.value.isStreaming) return
        lastQuestion = question
        assistantMessageId = null
        _uiState.update { it.copy(input = "", isStreaming = true, streamingText = "", retrievalStatus = "Planning retrieval", errorMessage = null, canRetry = false) }
        val clientId = UUID.randomUUID().toString()
        activeTurnJob = viewModelScope.launch {
            try {
                runner.ask(accountId, _uiState.value.activeConversationId, question, clientId).collect { event ->
                    when (event) {
                        is AssistantStreamEvent.Started -> { assistantMessageId = event.assistantMessageId; _uiState.update { it.copy(activeConversationId = event.conversationId) } }
                        is AssistantStreamEvent.RetrievalProgress -> _uiState.update { it.copy(retrievalStatus = "Searching ${event.strategy.name.lowercase().replace('_', ' ')} (${event.completed}/${event.total})") }
                        is AssistantStreamEvent.PartialAnswer -> _uiState.update { s -> s.copy(streamingText = if (s.streamingText.isBlank()) event.text else s.streamingText + "\n" + event.text) }
                        is AssistantStreamEvent.Citations -> Unit
                        is AssistantStreamEvent.Completed -> finishTurn()
                        is AssistantStreamEvent.Failed -> _uiState.update { it.copy(isStreaming = false, streamingText = "", retrievalStatus = null, errorMessage = event.message, canRetry = event.retryable) }
                        is AssistantStreamEvent.Cancelled -> finishTurn()
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled } catch (_: Throwable) {
                _uiState.update { it.copy(isStreaming = false, streamingText = "", retrievalStatus = null, errorMessage = "The assistant could not finish. Try again.", canRetry = true) }
            }
        }
    }
    private fun finishTurn() {
        activeTurnJob = null
        assistantMessageId = null
        _uiState.update { it.copy(isStreaming = false, streamingText = "", retrievalStatus = null, errorMessage = null, canRetry = false) }
    }
    fun cancel() { assistantMessageId?.let { runner.cancel(it) } }
    fun retry() { lastQuestion?.let { send(it) } }
    fun sendSuggestion(text: String) = send(text)
    companion object { const val INPUT_LIMIT = 2000 }
}
