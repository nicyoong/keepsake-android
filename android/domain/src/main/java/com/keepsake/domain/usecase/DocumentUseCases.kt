package com.keepsake.domain.usecase

import com.keepsake.core.common.Result
import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Observes every active document, newest first. */
class ObserveDocuments(private val documents: DocumentRepository) {
    operator fun invoke(): Flow<List<Document>> = documents.observeActive()
}

/** Observes the most recent documents for the home screen. */
class ObserveRecentDocuments(
    private val documents: DocumentRepository,
    private val limit: Int = DEFAULT_LIMIT,
) {
    operator fun invoke(): Flow<List<Document>> =
        documents.observeRecent(limit).map { recent -> recent.take(limit) }

    companion object {
        const val DEFAULT_LIMIT = 5
    }
}

/** Loads one document, failing with a clear error when it is not stored. */
class GetDocumentById(private val documents: DocumentRepository) {
    @Suppress("UNCHECKED_CAST")
    suspend operator fun invoke(id: String): Result<Document> {
        val document = documents.byId(id)
        return if (document != null) Result.Success(document)
        else Result.Failure(NoSuchElementException("Document $id is not stored")) as Result<Document>
    }
}

/** Renames a document and stores its summary. */
class SaveDocumentMetadata(private val documents: DocumentRepository) {
    @Suppress("UNCHECKED_CAST")
    suspend operator fun invoke(
        id: String,
        title: String,
        summary: String?,
        at: Long,
    ): Result<Unit> {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            return Result.Failure(IllegalArgumentException("Title is required")) as Result<Unit>
        }
        return if (documents.updateMetadata(id, trimmed, summary, at)) {
            Result.Success(Unit)
        } else {
            Result.Failure(NoSuchElementException("Document $id is not stored")) as Result<Unit>
        }
    }
}

/** Soft deletes a document so it leaves the library and replicates as a delete. */
class DeleteDocument(private val documents: DocumentRepository) {
    @Suppress("UNCHECKED_CAST")
    suspend operator fun invoke(id: String, at: Long): Result<Unit> =
        if (documents.softDelete(id, at)) Result.Success(Unit)
        else Result.Failure(NoSuchElementException("Document $id is not stored")) as Result<Unit>
}


