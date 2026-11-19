package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.common.Result
import com.keepsake.domain.TagRepository
import com.keepsake.domain.usecase.DeleteDocument
import com.keepsake.domain.usecase.GetDocumentById
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Owns one document, identified by the navigation arguments. */
@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getDocument: GetDocumentById,
    private val deleteDocument: DeleteDocument,
    private val tags: TagRepository,
) : ViewModel() {

    private val id: String = savedStateHandle[ARGUMENT_ID] ?: error("documentId is required")
    private val failed = MutableStateFlow<String?>(null)
    private val deleted = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the document is deleted so the screen can leave. */
    val events: Flow<Unit> = deleted.receiveAsFlow()

    private val loaded: Flow<Result<com.keepsake.core.model.Document>> = flow { emit(getDocument(id)) }

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        loaded,
        tags.observeTagsForDocument(id),
        failed,
    ) { result, tagList, loadError ->
        val failure = (result as? Result.Failure)?.error
        DocumentDetailUiState(
            document = result.getOrNull(),
            tags = tagList,
            isLoading = false,
            errorMessage = loadError ?: failure?.takeIf { it !is NoSuchElementException }?.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DocumentDetailUiState())

    fun delete() {
        viewModelScope.launch {
            when (deleteDocument(id, System.currentTimeMillis())) {
                is Result.Success -> deleted.send(Unit)
                is Result.Failure -> failed.value = "Could not delete this document"
            }
        }
    }
}

/** Navigation argument name shared with the route definition. */
const val ARGUMENT_ID = "documentId"
