package com.keepsake.domain.search

/**
 * Keeps the derived search index in step with one document. Every write path that
 * changes searchable content calls this after the canonical write succeeds.
 */
interface DocumentIndexer {
    suspend fun reindex(documentId: String)

    suspend fun remove(documentId: String)
}

/** Used where no index exists, such as unit tests of unrelated repositories. */
object NoDocumentIndexer : DocumentIndexer {
    override suspend fun reindex(documentId: String) = Unit

    override suspend fun remove(documentId: String) = Unit
}
