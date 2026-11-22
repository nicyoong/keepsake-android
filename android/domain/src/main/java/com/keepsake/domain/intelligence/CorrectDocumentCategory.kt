package com.keepsake.domain.intelligence

/** Stores the user's category choice without discarding extracted fields. */
class CorrectDocumentCategory(
    private val repository: IntelligenceReviewRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(documentId: String, category: DocumentCategory): Boolean =
        repository.correctCategory(documentId, category, now())
}
