package com.keepsake.domain.processing

/**
 * Decides whether an embedded PDF page needs OCR. A page whose embedded text has fewer
 * than [MIN_TEXT_CHARACTERS] letters or digits is treated as a scan: it may hold only a
 * page number, a stamp or a stray glyph. Empty pages are also sent to OCR, which costs
 * one render and returns nothing, instead of being assumed blank.
 */
object EmbeddedTextPolicy {
    const val MIN_TEXT_CHARACTERS = 24

    fun meaningfulCharacters(text: String): Int = text.count { it.isLetterOrDigit() }

    fun needsOcr(normalizedText: String): Boolean =
        meaningfulCharacters(normalizedText) < MIN_TEXT_CHARACTERS
}
