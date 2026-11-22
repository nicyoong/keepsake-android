package com.keepsake.domain.search

/**
 * A user query after parsing. [Valid] carries a FTS5 expression built only from
 * quoted, escaped terms, never the raw input. [Empty] and [Invalid] are distinct
 * so the UI can show the right state instead of an empty result list.
 */
sealed interface ParsedSearchQuery {
    data object Empty : ParsedSearchQuery

    data class Invalid(val message: String) : ParsedSearchQuery

    data class Valid(
        val expression: String,
        val terms: List<String>,
        val phrases: List<String>,
        val prefixes: List<String>,
        val exclusions: List<String>,
    ) : ParsedSearchQuery
}
