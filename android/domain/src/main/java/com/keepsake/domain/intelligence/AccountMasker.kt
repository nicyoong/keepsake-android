package com.keepsake.domain.intelligence

/** Keeps only the last four digits of a long account identifier. */
object AccountMasker {
    fun mask(raw: String): String {
        val trimmed = raw.trim()
        val digits = trimmed.filter(Char::isDigit)
        return if (digits.length <= 4) trimmed else "****" + digits.takeLast(4)
    }
}
