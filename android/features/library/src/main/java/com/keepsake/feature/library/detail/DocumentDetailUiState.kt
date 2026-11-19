package com.keepsake.feature.library.detail

import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag

data class DocumentDetailUiState(
    val document: Document? = null,
    val tags: List<Tag> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) {
    val isMissing: Boolean
        get() = !isLoading && errorMessage == null && document == null

    val isFileUnavailable: Boolean
        get() = document != null && document.storagePath.isBlank()
}
