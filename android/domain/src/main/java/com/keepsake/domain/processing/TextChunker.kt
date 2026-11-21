package com.keepsake.domain.processing

/**
 * Deterministic splitter of one page into overlapping chunks. Breaks prefer a paragraph,
 * then a line, then a space, so words are not cut. A paragraph longer than the target still
 * splits at the target size. The same text and config always produce the same chunks.
 */
class TextChunker(private val config: ChunkConfig = ChunkConfig()) {

    fun chunk(page: PageText): List<TextChunkDraft> = chunk(page.pageNumber, page.text)

    fun chunk(pageNumber: Int, text: String): List<TextChunkDraft> {
        if (text.isBlank()) return emptyList()
        val chunks = ArrayList<TextChunkDraft>()
        var start = 0
        while (start < text.length) {
            val hardEnd = minOf(start + config.targetSize, text.length)
            val end = if (hardEnd == text.length) hardEnd else boundary(text, start, hardEnd)
            val slice = text.substring(start, end)
            if (slice.isNotBlank()) {
                chunks.add(TextChunkDraft(pageNumber, chunks.size, slice, start, end))
            }
            if (end >= text.length) break
            start = nextStart(text, end)
        }
        return chunks
    }

    /** Last paragraph break, line break or space at least minSize into the window. */
    private fun boundary(text: String, start: Int, hardEnd: Int): Int {
        val floor = minOf(start + config.minSize, hardEnd)
        for (marker in listOf("\n\n", "\n", " ")) {
            val index = text.lastIndexOf(marker, hardEnd - 1)
            if (index >= floor) return index
        }
        return hardEnd
    }

    /** Steps the overlap back, then moves forward off a word that would be cut in half. */
    private fun nextStart(text: String, end: Int): Int {
        val proposed = end - config.overlap
        var index = if (proposed <= 0) end else proposed
        if (index <= 0 || index >= text.length) return index
        if (text[index - 1].isLetterOrDigit() && text[index].isLetterOrDigit()) {
            while (index < text.length && text[index].isLetterOrDigit()) index++
        }
        return if (index <= end - config.minSize || index >= text.length) end else index
    }
}
