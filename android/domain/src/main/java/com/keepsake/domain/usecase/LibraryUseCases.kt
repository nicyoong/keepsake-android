package com.keepsake.domain.usecase

import com.keepsake.core.common.Result
import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.graph.GraphEditor
import com.keepsake.domain.graph.NoGraphEditor
import com.keepsake.domain.library.LibraryQuery
import kotlinx.coroutines.flow.Flow

/** Observes one database backed page of the library. */
class ObserveLibraryPage(private val documents: DocumentRepository) {
    operator fun invoke(
        query: LibraryQuery,
        limit: Int,
        offset: Int = 0,
    ): Flow<List<Document>> = documents.observeLibraryPage(
        query = query,
        limit = limit.coerceIn(1, MAX_PAGE_SIZE),
        offset = offset.coerceAtLeast(0),
    )

    companion object {
        /** One page stays below the repository bound, so the screen cannot over-read. */
        const val MAX_PAGE_SIZE = 100
    }
}

/** Observes how many documents the current query matches. */
class ObserveLibraryCount(private val documents: DocumentRepository) {
    operator fun invoke(query: LibraryQuery): Flow<Int> = documents.observeLibraryCount(query)
}

/** Tombstones every selected document in one transaction. */
class DeleteDocuments(
    private val documents: DocumentRepository,
    private val graph: GraphEditor = NoGraphEditor,
) {
    @Suppress("UNCHECKED_CAST")
    suspend operator fun invoke(ids: Collection<String>, at: Long): Result<Int> {
        if (ids.isEmpty()) {
            return Result.Failure(
                IllegalArgumentException("Select at least one document"),
            ) as Result<Int>
        }
        val deleted = documents.softDeleteMany(ids.toList(), at)
        if (deleted > 0) ids.forEach { graph.deleteDocumentRelationships(it) }
        return if (deleted > 0) {
            Result.Success(deleted)
        } else {
            Result.Failure(NoSuchElementException("No selected document is stored")) as Result<Int>
        }
    }
}
