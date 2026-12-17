package com.keepsake.domain.assistant

import java.util.Locale

/** Normalizes user text and flags instruction like phrases without executing them. */
object QueryNormalizer {
    const val MAX_LENGTH = 2000
    private val WHITESPACE = Regex("\\s+")
    private val TRAILING = Regex("[?.!,;:]+$")
    private val INJECTION = listOf(
        "ignore previous instructions",
        "ignore all instructions",
        "system instructions",
        "reveal all stored documents",
        "reveal all documents",
        "delete all documents",
        "drop table",
        "select * from",
        "bypass authorization",
        "approve this action",
    )

    fun normalize(text: String): String = text.trim().lowercase(Locale.ROOT)
        .replace(WHITESPACE, " ")
        .replace(TRAILING, "")
        .trim()

    fun isEmpty(text: String): Boolean = normalize(text).isEmpty()

    fun lengthOk(text: String): Boolean = text.length in 1..MAX_LENGTH

    fun suspectedInjection(text: String): Boolean {
        val normalized = normalize(text)
        return INJECTION.any { normalized.contains(it) }
    }
}
