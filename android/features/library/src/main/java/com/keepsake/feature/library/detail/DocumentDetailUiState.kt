package com.keepsake.feature.library.detail

import com.keepsake.core.model.Chunk
import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.processing.PageText

data class DocumentDetailUiState(
    val document: Document? = null,
    val tags: List<Tag> = emptyList(),
    val pages: List<PageText> = emptyList(),
    val chunks: List<Chunk> = emptyList(),
    val processing: ProcessingUiState? = null,
    val intelligence: DocumentIntelligence? = null,
    val findings: List<ReconciliationFinding> = emptyList(),
    val findingTitles: Map<String, String> = emptyMap(),
    val findingsErrorMessage: String? = null,
    val isAnalyzing: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isRetrying: Boolean = false,
    val focus: SearchFocus? = null,
) {
    val isMissing: Boolean
        get() = !isLoading && errorMessage == null && document == null

    val isFileUnavailable: Boolean
        get() = document != null && document.storagePath.isBlank()

    val extractedPageCount: Int
        get() = pages.count { it.text.isNotBlank() }
}
