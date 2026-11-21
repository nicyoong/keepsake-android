package com.keepsake.domain.processing

import com.keepsake.core.model.Document
import java.io.File

/**
 * Turns one stored document into normalized page text. Implementations live in an
 * Android module and raise [DocumentProcessingException] for a classified failure.
 */
interface DocumentTextExtractor {
    suspend fun extract(
        document: Document,
        file: File,
        onStage: suspend (ProcessingStage) -> Unit,
        onProgress: suspend (completedPages: Int, totalPages: Int) -> Unit,
    ): ExtractedDocument
}
