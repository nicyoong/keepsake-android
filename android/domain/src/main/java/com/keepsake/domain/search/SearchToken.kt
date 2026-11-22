package com.keepsake.domain.search

/** One lexical unit of a user query before it becomes a FTS5 expression. */
internal data class SearchToken(val text: String, val kind: SearchTokenKind)

internal enum class SearchTokenKind {
    TERM,
    PHRASE,
    PREFIX,
    EXCLUDE_TERM,
    EXCLUDE_PHRASE,
    EXCLUDE_PREFIX;

    val isExclusion: Boolean
        get() = this == EXCLUDE_TERM || this == EXCLUDE_PHRASE || this == EXCLUDE_PREFIX

    val isPrefix: Boolean
        get() = this == PREFIX || this == EXCLUDE_PREFIX

    fun excluding(): SearchTokenKind = when (this) {
        TERM -> EXCLUDE_TERM
        PHRASE -> EXCLUDE_PHRASE
        PREFIX -> EXCLUDE_PREFIX
        else -> this
    }
}

internal sealed interface TokenizeOutcome {
    data class Tokens(val tokens: List<SearchToken>) : TokenizeOutcome
    data class Invalid(val message: String) : TokenizeOutcome
}
