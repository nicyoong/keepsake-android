package com.keepsake.feature.library.detail

/** Where a search result led: a page, a text chunk and the phrase to highlight. */
data class SearchFocus(
    val page: Int? = null,
    val chunkId: String? = null,
    val phrase: String? = null,
)

/**
 * Case insensitive, non overlapping ranges of [phrase] inside [text]. A blank
 * phrase returns nothing, so the detail screen never fakes a highlight.
 */
internal fun matchRanges(text: String, phrase: String?): List<IntRange> {
    val needle = phrase?.trim().orEmpty()
    if (needle.isEmpty() || text.isEmpty()) return emptyList()
    val ranges = mutableListOf<IntRange>()
    var index = text.indexOf(needle, ignoreCase = true)
    while (index >= 0) {
        ranges += index until index + needle.length
        index = text.indexOf(needle, startIndex = index + needle.length, ignoreCase = true)
    }
    return ranges
}

/** True when this page should show the search highlight. */
internal fun SearchFocus.appliesTo(page: Int): Boolean = this.page == null || this.page == page
