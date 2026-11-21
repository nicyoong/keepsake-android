package com.keepsake.domain.processing

/** Where the text of one page came from. */
enum class TextSource { EMBEDDED, OCR }

/**
 * Normalized text of one page. [pageNumber] is one based and [text] is the normalized
 * page text, which is also the coordinate space of every chunk offset on that page.
 */
data class PageText(
    val pageNumber: Int,
    val text: String,
    val source: TextSource,
    val confidence: Float? = null,
)

/**
 * The pages of one document in reading order. Pages are numbered from one without gaps,
 * so a page that produced no text is still present as an empty string.
 */
data class ExtractedDocument(val pages: List<PageText>) {
    init {
        require(pages.map { it.pageNumber } == (1..pages.size).toList()) {
            "pages must be numbered from one without gaps"
        }
    }

    val isEmpty: Boolean
        get() = pages.none { it.text.isNotBlank() }

    /** One based numbers of the pages where OCR produced the text. */
    val ocrPages: List<Int>
        get() = pages.filter { it.source == TextSource.OCR && it.text.isNotBlank() }
            .map { it.pageNumber }

    val characterCount: Int
        get() = pages.sumOf { it.text.length }

    fun page(pageNumber: Int): PageText? = pages.firstOrNull { it.pageNumber == pageNumber }

    companion object {
        val Empty = ExtractedDocument(emptyList())
    }
}
