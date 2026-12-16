package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.common.Result
import com.keepsake.core.model.Document
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.intelligence.AnalyzeDocument
import com.keepsake.domain.intelligence.CorrectDocumentCategory
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.FieldAction
import com.keepsake.domain.intelligence.IntelligenceRepository
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationRepository
import com.keepsake.domain.intelligence.ReviewField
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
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
    private val intelligence: IntelligenceRepository,
    private val analyzeDocument: AnalyzeDocument,
    private val reviewField: ReviewField,
    private val categoryCorrection: CorrectDocumentCategory,
    private val reconciliation: ReconciliationRepository,
) : ViewModel() {

    private val id: String = savedStateHandle[ARGUMENT_ID] ?: error("documentId is required")
    private val focus = SearchFocus(
        page = savedStateHandle.get<Int>(ARGUMENT_PAGE),
        chunkId = savedStateHandle[ARGUMENT_CHUNK],
        phrase = savedStateHandle[ARGUMENT_HIGHLIGHT],
    )
    private val failed = MutableStateFlow<String?>(null)
    private val retrying = MutableStateFlow(false)
    private val analyzing = MutableStateFlow(false)
    private val deleted = Channel<Unit>(Channel.BUFFERED)

    /** Emits once the document is deleted so the screen can leave. */
    val events: Flow<Unit> = deleted.receiveAsFlow()

    private val loaded: Flow<Result<Document>> = flow { emit(getDocument(id)) }

    private val base = combine(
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
            focus = focus,
            errorMessage = loadError
                ?: failure?.takeIf { it !is NoSuchElementException }?.message,
        )
    }
    private val findings: Flow<FindingsState> = reconciliation.observeForDocument(id)
        .map { list ->
            val otherIds = list.flatMap { listOf(it.left.documentId, it.right.documentId) }
                .filter { it != id }
                .distinct()
            val titles = otherIds.associateWith { other ->
                getDocument(other).getOrNull()?.title ?: "Another document"
            }
            FindingsState(findings = list, titles = titles)
        }
        .catch { emit(FindingsState(error = FINDINGS_ERROR)) }

    private val content: Flow<DocumentDetailUiState> = combine(
        base,
        intelligence.observe(id),
        findings,
    ) { state, analysis, loaded ->
        state.copy(
            intelligence = analysis,
            findings = loaded.findings,
            findingTitles = loaded.titles,
            findingsErrorMessage = loaded.error,
        )
    }

    val uiState: StateFlow<DocumentDetailUiState> = combine(
        content,
        jobs.observeJobs(id),
        retrying,
        analyzing,
    ) { state, jobList, isRetrying, isAnalyzing ->
        state.copy(
            processing = jobList.toProcessingUiState(),
            isRetrying = isRetrying,
            isAnalyzing = isAnalyzing,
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

    fun analyze() {
        if (analyzing.value) return
        viewModelScope.launch {
            analyzing.value = true
            analyzeDocument(id)
            analyzing.value = false
        }
    }

    fun review(fieldId: String, action: FieldAction, value: String? = null) {
        viewModelScope.launch {
            val applied = when (action) {
                FieldAction.CONFIRM -> reviewField.confirm(id, fieldId)
                FieldAction.EDIT -> reviewField.edit(id, fieldId, value.orEmpty())
                FieldAction.REJECT -> reviewField.reject(id, fieldId)
                FieldAction.UNCERTAIN -> reviewField.markUncertain(id, fieldId)
            }
            if (!applied) failed.value = "Could not save this review"
        }
    }

    fun correctCategory(category: DocumentCategory) {
        viewModelScope.launch { categoryCorrection(id, category) }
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

private data class FindingsState(
    val findings: List<ReconciliationFinding> = emptyList(),
    val titles: Map<String, String> = emptyMap(),
    val error: String? = null,
)

private const val FINDINGS_ERROR = "Could not load related findings"

/** Navigation argument names shared with the route definition. */
const val ARGUMENT_ID = "documentId"
const val ARGUMENT_PAGE = "page"
const val ARGUMENT_CHUNK = "chunkId"
const val ARGUMENT_HIGHLIGHT = "highlight"
