package com.keepsake.feature.ingest

import com.keepsake.core.common.Result
import com.keepsake.core.ui.UiState
import com.keepsake.domain.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class IngestViewModel @Inject constructor(
    private val repository: DocumentRepository,
) {
    private val _state = MutableStateFlow<UiState<List<com.keepsake.core.model.Document>>>(
        UiState.Loading
    )
    val state: StateFlow<UiState<List<com.keepsake.core.model.Document>>> = _state

    fun load() {
        kotlinx.coroutines.coroutineScope {
            launch {
                _state.value = UiState.Ready(emptyList())
            }
        }
    }
}
