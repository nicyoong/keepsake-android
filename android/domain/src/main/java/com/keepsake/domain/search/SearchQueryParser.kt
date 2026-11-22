package com.keepsake.domain.search

/**
 * Builds a FTS5 expression from user text. Every term is wrapped in quotes with
 * embedded quotes doubled, so punctuation and FTS5 operators typed by the user
 * stay literal and can never change the query structure. Terms combine with AND,
 * exclusions combine with OR and are subtracted from the positive part.
 */
object SearchQueryParser {
    const val MAX_INPUT_LENGTH = 200
    const val TOO_LONG = "Search is too long"
    const val NO_POSITIVE = "Add a word to search for"

    fun parse(input: String): ParsedSearchQuery {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ParsedSearchQuery.Empty
        if (trimmed.length > MAX_INPUT_LENGTH) return ParsedSearchQuery.Invalid(TOO_LONG)
        return when (val outcome = SearchTokenizer.tokenize(trimmed)) {
            is TokenizeOutcome.Invalid -> ParsedSearchQuery.Invalid(outcome.message)
            is TokenizeOutcome.Tokens -> build(outcome.tokens)
        }
    }

    private fun build(tokens: List<SearchToken>): ParsedSearchQuery {
        val positive = tokens.filterNot { it.kind.isExclusion }
        val negative = tokens.filter { it.kind.isExclusion }
        if (positive.isEmpty()) {
            return if (tokens.isEmpty()) ParsedSearchQuery.Empty
            else ParsedSearchQuery.Invalid(NO_POSITIVE)
        }
        val match = positive.joinToString(" AND ") { it.expression() }
        val expression = if (negative.isEmpty()) {
            match
        } else {
            "($match) NOT (" + negative.joinToString(" OR ") { it.expression() } + ")"
        }
        return ParsedSearchQuery.Valid(
            expression = expression,
            terms = tokens.ofKind(SearchTokenKind.TERM, SearchTokenKind.EXCLUDE_TERM),
            phrases = tokens.ofKind(SearchTokenKind.PHRASE, SearchTokenKind.EXCLUDE_PHRASE),
            prefixes = tokens.ofKind(SearchTokenKind.PREFIX, SearchTokenKind.EXCLUDE_PREFIX),
            exclusions = negative.map { it.text },
        )
    }

    private fun List<SearchToken>.ofKind(vararg kinds: SearchTokenKind): List<String> =
        filter { it.kind in kinds }.map { it.text }

    private fun SearchToken.expression(): String =
        quote(text) + if (kind.isPrefix) "*" else ""

    private fun quote(text: String): String = "\"" + text.replace("\"", "\"\"") + "\""
}
