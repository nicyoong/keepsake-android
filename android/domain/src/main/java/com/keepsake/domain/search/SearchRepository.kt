package com.keepsake.domain.search

/**
 * The local full text index. Search never leaves the device and results are
 * read from the derived FTS index, not from a LIKE scan of the document tables.
 */
interface SearchRepository {
    suspend fun search(request: SearchRequest): SearchPage

    /** Rebuilds the index rows of one document from canonical data. */
    suspend fun reindexDocument(documentId: String): Boolean

    /** Drops every index row of a document, including a soft deleted one. */
    suspend fun removeDocument(documentId: String)

    /** Rebuilds the whole derived index. Canonical data is untouched. */
    suspend fun rebuild(): IndexReport

    /** Counts index inconsistencies without changing anything. */
    suspend fun diagnose(): IndexReport

    suspend fun indexedDocumentCount(): Int

    suspend fun filterOptions(): SearchFilterOptions
}
