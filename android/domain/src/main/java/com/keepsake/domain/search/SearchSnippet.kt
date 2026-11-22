package com.keepsake.domain.search

/** One run of snippet text, highlighted when the full text index matched inside it. */
data class SnippetSegment(val text: String, val highlighted: Boolean)

/**
 * A snippet built from the indexed source text. Segments preserve the original
 * characters and order, so the UI can render highlights without parsing markup.
 */
data class SearchSnippet(val segments: List<SnippetSegment>) {
    val plainText: String
        get() = segments.joinToString(separator = "") { it.text }

    val hasHighlight: Boolean
        get() = segments.any { it.highlighted }

    val isEmpty: Boolean
        get() = segments.all { it.text.isEmpty() }

    companion object {
        val Empty = SearchSnippet(emptyList())
    }
}
