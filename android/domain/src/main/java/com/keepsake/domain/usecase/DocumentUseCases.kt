package com.keepsake.domain.usecase

import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import kotlinx.coroutines.flow.Flow

/** Observes every active document, newest first. */
class ObserveDocuments(private val documents: DocumentRepository) {
    operator fun invoke(): Flow<List<Document>> = documents.observeActive()
}


