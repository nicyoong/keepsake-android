package com.keepsake.domain.search

/**
 * Turns the two control characters the search query inserts around matches into
 * highlight segments. Text is never treated as markup: only the markers are read,
 * and every other character stays in the snippet exactly as indexed.
 */
object SnippetParser {
    const val OPEN: Char = '\u0001'
    const val CLOSE: Char = '\u0002'

    fun parse(raw: String?): SearchSnippet {
        if (raw.isNullOrEmpty()) return SearchSnippet.Empty
        val segments = mutableListOf<SnippetSegment>()
        val buffer = StringBuilder()
        var highlighted = false

        fun flush() {
            if (buffer.isNotEmpty()) {
                segments += SnippetSegment(buffer.toString(), highlighted)
                buffer.clear()
            }
        }

        raw.forEach { char ->
            when (char) {
                OPEN -> {
                    flush()
                    highlighted = true
                }
                CLOSE -> {
                    flush()
                    highlighted = false
                }
                else -> buffer.append(char)
            }
        }
        flush()
        return SearchSnippet(segments)
    }
}
