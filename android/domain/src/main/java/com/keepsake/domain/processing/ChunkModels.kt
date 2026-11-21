package com.keepsake.domain.processing

/**
 * One chunk of normalized page text. [startOffset] is inclusive and [endOffset] is
 * exclusive, both index into the page text, so `pageText.substring(start, end) == text`
 * always holds. [index] is the chunk order inside the whole document.
 */
data class TextChunkDraft(
    val pageNumber: Int,
    val index: Int,
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
)

/** Chunk size, overlap and the smallest slice worth emitting, all in characters. */
data class ChunkConfig(
    val targetSize: Int = 800,
    val overlap: Int = 120,
    val minSize: Int = 48,
) {
    init {
        require(targetSize > 0) { "targetSize must be positive" }
        require(overlap in 0 until targetSize) { "overlap must be below targetSize" }
        require(minSize in 1..targetSize) { "minSize must be within targetSize" }
    }
}
