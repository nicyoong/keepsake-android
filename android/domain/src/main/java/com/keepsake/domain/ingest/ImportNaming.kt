package com.keepsake.domain.ingest

/**
 * Turns a name supplied by another application into a display name. It is never used
 * as a filesystem path: separators, control characters and surrounding dots are removed
 * and the result is bounded, so a hostile name cannot escape a storage folder.
 */
object ImportNaming {
    const val FALLBACK_NAME = "Untitled document"
    const val MAX_NAME_LENGTH = 120

    fun displayName(raw: String?): String {
        val leaf = raw.orEmpty().substringAfterLast('/').substringAfterLast('\\')
        val cleaned = leaf
            .filterNot { it.isISOControl() }
            .trim()
            .trim('.', ' ')
        return cleaned.take(MAX_NAME_LENGTH).ifBlank { FALLBACK_NAME }
    }
}
