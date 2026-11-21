package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.common.Result
import com.keepsake.core.model.Document
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.TagRepository
import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.processing.RetryProcessing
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

/** Owns one document, its extracted text and its processing status. */
@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getDocument: GetDocumentById,
    private val deleteDocument: DeleteDocument,
    private val tags: TagRepository,
    private val extractions: ExtractionRepository,
    private val jobs: ProcessingJobRepository,
    private val retryProcessing: RetryProcessing,
) : ViewModel() {

    private val id: String = savedStateHandle[ARGUMENT_ID] ?: error("documentId is required")
    private val failed = MutableStateFlow<String?>(null)
    private val retrying = MutableStateFlow(false)
    private val deleted = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the document is deleted so the screen can leave. */
    val events: Flow<Unit> = deleted.receiveAsFlow()

    private val loaded: Flow<Result<Document>> = flow { emit(getDocument(id)) }

    private val content = combine(
        loaded,
        tags.observeTagsForDocument(id),
        failed,
        extractions.observePages(id),
        extractions.observeChunks(id),
    ) { result, tagList, loadError, pageList, chunkList ->
        val failure = (result as? Result.Failure)?.error
        DocumentDetailUiState(
            document = result.getOrNull(),
            tags = tagList,
            pages = pageList,
            chunks = chunkList,
            isLoading = false,
            errorMessage = loadError
                ?: failure?.takeIf { it !is NoSuchElementException }?.message,
        )
    }

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        content,
        jobs.observeJobs(id),
        retrying,
    ) { state, jobList, isRetrying ->
        state.copy(
            processing = jobList.toProcessingUiState(),
            isRetrying = isRetrying,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DocumentDetailUiState())

    fun retry() {
        if (retrying.value) return
        viewModelScope.launch {
            retrying.value = true
            val started = retryProcessing(id)
            retrying.value = false
            if (!started) failed.value = "Could not restart processing"
        }
    }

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
