package com.keepsake.domain.intelligence

/** One line of chunk text with its absolute offset inside the chunk. */
data class LocatedLine(
    val pageNumber: Int?,
    val chunkId: String,
    val text: String,
    val start: Int,
) {
    val end: Int
        get() = start + text.length

    fun evidence(): Evidence = Evidence(pageNumber, chunkId, start, end, text)
}
