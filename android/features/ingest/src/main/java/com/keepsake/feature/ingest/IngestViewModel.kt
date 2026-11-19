package com.keepsake.feature.ingest

import androidx.lifecycle.ViewModel
import com.keepsake.core.common.Result
import com.keepsake.core.model.Document
import com.keepsake.core.ui.UiState
import com.keepsake.domain.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class IngestViewModel @Inject constructor(
    private val repository: DocumentRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Document>>>(
        UiState.Loading
    )
    val state: StateFlow<UiState<List<Document>>> = _state

    fun load() {
        _state.value = UiState.Ready(emptyList())
    }
}
