package com.keepsake.domain.search

/**
 * Splits a query into terms, quoted phrases, prefixes and exclusions. A quote
 * starts a phrase, a trailing star marks a prefix and a leading minus excludes.
 * Tokens without a letter or digit are dropped because FTS5 cannot match them.
 */
internal object SearchTokenizer {
    const val MAX_TOKENS = 16
    const val UNCLOSED_QUOTE = "Close the quoted phrase"
    const val TOO_MANY = "Use at most $MAX_TOKENS words"

    fun tokenize(input: String): TokenizeOutcome {
        val tokens = mutableListOf<SearchToken>()
        val buffer = StringBuilder()
        var inQuotes = false
        var excluding = false
        var overflow = false
        var index = 0

        fun emit(kind: SearchTokenKind, text: String) {
            val cleaned = text.trim()
            if (cleaned.isEmpty() || cleaned.none { it.isLetterOrDigit() }) return
            if (tokens.size >= MAX_TOKENS) {
                overflow = true
                return
            }
            tokens += SearchToken(cleaned, if (excluding) kind.excluding() else kind)
        }

        fun flushTerm() {
            if (buffer.isEmpty()) return
            var text = buffer.toString()
            buffer.clear()
            val prefix = text.endsWith("*")
            if (prefix) text = text.dropLast(1)
            emit(if (prefix) SearchTokenKind.PREFIX else SearchTokenKind.TERM, text)
            excluding = false
        }

        while (index < input.length) {
            val char = input[index]
            when {
                char == '"' && !inQuotes -> {
                    flushTerm()
                    inQuotes = true
                }
                char == '"' && inQuotes -> {
                    inQuotes = false
                    var prefix = false
                    if (index + 1 < input.length && input[index + 1] == '*') {
                        prefix = true
                        index++
                    }
                    emit(
                        if (prefix) SearchTokenKind.PREFIX else SearchTokenKind.PHRASE,
                        buffer.toString(),
                    )
                    buffer.clear()
                    excluding = false
                }
                inQuotes -> buffer.append(char)
                char.isWhitespace() -> if (buffer.isEmpty()) excluding = false else flushTerm()
                char == '-' && buffer.isEmpty() -> excluding = true
                else -> buffer.append(char)
            }
            index++
        }
        if (inQuotes) return TokenizeOutcome.Invalid(UNCLOSED_QUOTE)
        flushTerm()
        if (overflow) return TokenizeOutcome.Invalid(TOO_MANY)
        return TokenizeOutcome.Tokens(tokens)
    }
}
