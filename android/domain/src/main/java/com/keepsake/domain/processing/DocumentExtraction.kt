package com.keepsake.domain.processing

import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ingest.DocumentFileStorage

/** Result of reading and extracting one stored document. */
sealed interface ExtractionAttempt {
    data class Ready(
        val document: Document,
        val pages: ExtractedDocument,
        val durationMillis: Long,
    ) : ExtractionAttempt

    data class Unavailable(val error: ProcessingError) : ExtractionAttempt
}

/** Opens the stored copy and runs the extractor without writing to the database. */
class DocumentExtraction(
    private val documents: DocumentRepository,
    private val storage: DocumentFileStorage,
    private val extractor: DocumentTextExtractor,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun attempt(
        documentId: String,
        onStage: suspend (ProcessingStage) -> Unit,
    ): ExtractionAttempt {
        val document = documents.byId(documentId)
            ?: return ExtractionAttempt.Unavailable(ProcessingError.MissingSource(documentId))
        if (!storage.exists(document.storagePath)) {
            return ExtractionAttempt.Unavailable(ProcessingError.MissingSource(document.storagePath))
        }
        if (DocumentTypeDetector.kindOf(document.type) == DocumentKind.UNSUPPORTED) {
            return ExtractionAttempt.Unavailable(ProcessingError.UnsupportedFormat(document.type.name))
        }
        val started = now()
        val pages = extractor.extract(
            document = document,
            file = storage.localFile(document.storagePath),
            onStage = onStage,
            onProgress = { _, _ -> },
        )
        return ExtractionAttempt.Ready(document, pages, now() - started)
    }
}
