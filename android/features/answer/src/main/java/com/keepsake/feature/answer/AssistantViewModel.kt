package com.keepsake.feature.answer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.assistant.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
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
    fun toggleConversations() = _uiState.update { it.copy(showConversations = !it.showConversations) }
    fun toggleSettings() = _uiState.update { it.copy(showSettings = !it.showSettings) }
    fun dismissError() = _uiState.update { it.copy(errorMessage = null, canRetry = false) }
    companion object { const val INPUT_LIMIT = 2000 }
}
