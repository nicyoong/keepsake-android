package com.keepsake.domain.processing

import com.keepsake.core.model.Document
import java.io.File

/** In-memory extractor that reports the pages and stages a test asks for. */
internal class FakeDocumentTextExtractor(
    var pages: List<PageText> = listOf(PageText(1, "page text", TextSource.EMBEDDED)),
    var failure: ProcessingError? = null,
    var cancel: Boolean = false,
    var stages: List<ProcessingStage> = listOf(ProcessingStage.EXTRACTING_TEXT),
) : DocumentTextExtractor {
    val calls = mutableListOf<String>()

    override suspend fun extract(
        document: Document,
        file: File,
        onStage: suspend (ProcessingStage) -> Unit,
        onProgress: suspend (completedPages: Int, totalPages: Int) -> Unit,
    ): ExtractedDocument {
        calls += document.id
        stages.forEach { onStage(it) }
        onProgress(pages.size, pages.size)
        if (cancel) throw kotlinx.coroutines.CancellationException("cancelled")
        failure?.let { throw DocumentProcessingException(it) }
        return ExtractedDocument(pages)
    }
}
