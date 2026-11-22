package com.keepsake.domain.intelligence

/**
 * Normalizes a mention for exact matching only. It lowercases, collapses whitespace and
 * removes surrounding punctuation. It never removes words, so two similar names are not
 * treated as the same entity.
 */
object EntityNormalizer {
    private val whitespace = Regex("""\s+""")

    fun normalize(surface: String): String = surface
        .trim()
        .trim('.', ',', ';', ':', '"', '\'')
        .replace(whitespace, " ")
        .lowercase()
}
