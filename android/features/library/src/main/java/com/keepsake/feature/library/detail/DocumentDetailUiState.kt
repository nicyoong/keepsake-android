package com.keepsake.feature.library.detail

import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag

data class DocumentDetailUiState(
    val document: Document? = null,
    val tags: List<Tag> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
