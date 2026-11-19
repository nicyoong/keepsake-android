package com.keepsake.core.database

/**
 * Builds a LIKE pattern for a library search. Percent, underscore and backslash
 * typed by the user are escaped, so they match themselves instead of acting as
 * wildcards. Queries using this pattern must add ESCAPE '\\'.
 */
internal fun likePattern(text: String): String =
    "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
