package com.keepsake.domain.search

import kotlinx.coroutines.CancellationException

/** The outcome of one search call, explicit enough to drive every UI state. */
sealed interface SearchOutcome {
    data object EmptyQuery : SearchOutcome
    data class Invalid(val message: String) : SearchOutcome
    data class Results(val page: SearchPage) : SearchOutcome
    data class Failed(val message: String) : SearchOutcome
}

/**
 * Parses user text and reads one ranked page. Parsing happens before the database
 * is touched, so an empty or malformed query costs nothing.
 */
class SearchDocuments(private val repository: SearchRepository) {
    suspend operator fun invoke(
        query: String,
        filter: SearchFilter = SearchFilter(),
        cursor: SearchCursor? = null,
        limit: Int = SearchRequest.DEFAULT_LIMIT,
    ): SearchOutcome = when (val parsed = SearchQueryParser.parse(query)) {
        ParsedSearchQuery.Empty -> SearchOutcome.EmptyQuery
        is ParsedSearchQuery.Invalid -> SearchOutcome.Invalid(parsed.message)
        is ParsedSearchQuery.Valid -> try {
            SearchOutcome.Results(
                repository.search(SearchRequest(parsed, filter, limit, cursor)),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SearchOutcome.Failed(FAILED)
        }
    }

    companion object {
        const val FAILED = "Search is unavailable right now"
    }
}
