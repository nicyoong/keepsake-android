package com.keepsake.core.database

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.search.IndexReport
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchCursor
import com.keepsake.domain.search.SearchFilterOptions
import com.keepsake.domain.search.SearchOption
import com.keepsake.domain.search.SearchPage
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import com.keepsake.domain.search.SnippetParser
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads ranked pages from the FTS index and exposes index maintenance.
 *
 * FTS5 returns one row per indexed record, so several rows can belong to one
 * document. Each batch is read with a keyset cursor and the first row of every
 * document is kept, which selects that document's best ranked match and its
 * snippet. The scan is bounded per page, so a page never reads the whole index.
 */
@Singleton
class RoomSearchRepository @Inject constructor(
    private val index: SearchIndexDao,
    private val writer: SearchIndexWriter,
) : SearchRepository {

    override suspend fun search(request: SearchRequest): SearchPage {
        val seen = HashSet<String>()
        val results = mutableListOf<SearchResult>()
        val scanLimit = request.limit * CANDIDATE_FACTOR
        var scanned = 0
        var cursor = request.cursor
        var last: SearchRow? = null

        while (results.size < request.limit && scanned < scanLimit) {
            val batch = minOf(request.limit * 2, scanLimit - scanned)
            val rows = index.page(SearchQueryBuilder.page(request, batch, cursor))
            if (rows.isEmpty()) break
            var reachedLimit = false
            for (row in rows) {
                scanned++
                last = row
                if (seen.add(row.documentId)) {
                    results += row.toResult()
                    if (results.size == request.limit) {
                        reachedLimit = true
                        break
                    }
                }
            }
            val row = last ?: break
            if (reachedLimit) return page(results, SearchCursor(row.score, row.rowId), true)
            cursor = SearchCursor(row.score, row.rowId)
            if (rows.size < batch) return page(results, null, false)
        }
        val row = last
        return page(results, row?.let { SearchCursor(it.score, it.rowId) }, row != null)
    }

    override suspend fun reindexDocument(documentId: String): Boolean = writer.index(documentId)

    override suspend fun removeDocument(documentId: String) = writer.remove(documentId)

    override suspend fun rebuild(): IndexReport = writer.rebuild()

    override suspend fun diagnose(): IndexReport = writer.diagnose()

    override suspend fun indexedDocumentCount(): Int = index.indexedDocumentCount()

    override suspend fun filterOptions(): SearchFilterOptions = SearchFilterOptions(
        tags = index.tagOptions().map { SearchOption(it.id, it.label) },
        people = index.entityOptions("PERSON").map { SearchOption(it.id, it.label) },
        organizations = index.entityOptions("ORG").map { SearchOption(it.id, it.label) },
    )

    private fun page(results: List<SearchResult>, next: SearchCursor?, more: Boolean) =
        SearchPage(results, next.takeIf { more }, more)

    companion object {
        /** Candidate rows read per requested result, to absorb repeated documents. */
        const val CANDIDATE_FACTOR = 6
    }
}

private fun SearchRow.toResult() = SearchResult(
    documentId = documentId,
    title = title,
    fileName = fileName,
    type = DocType.valueOf(docType),
    state = IngestState.valueOf(state),
    snippet = SnippetParser.parse(snippet),
    page = page,
    chunkId = chunkId,
    category = SearchCategory.valueOf(category),
    score = score,
    createdAt = createdAt,
)
