package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.common.Result
import com.keepsake.domain.usecase.GetDocumentById
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** Owns one document, identified by the navigation arguments. */
@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getDocument: GetDocumentById,
) : ViewModel() {

    private val id: String = savedStateHandle[com.keepsake.feature.library.detail.ARGUMENT_ID] ?: error("documentId is required")

    val uiState: StateFlow<DocumentDetailUiState> = flow {
        val result = getDocument(id)
        val failure = (result as? Result.Failure)?.error
        emit(
            DocumentDetailUiState(
                document = result.getOrNull(),
                isLoading = false,
                errorMessage = failure?.takeIf { it !is NoSuchElementException }?.message,
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DocumentDetailUiState())
}

/** Navigation argument name shared with the route definition. */
const val ARGUMENT_ID = "documentId"
