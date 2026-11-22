package com.keepsake.domain.intelligence

/**
 * A span of original text that supports a value. Offsets are into the chunk text and
 * [quote] is the exact line the offsets select. Missing evidence means unverified.
 */
data class Evidence(
    val pageNumber: Int?,
    val chunkId: String?,
    val start: Int,
    val end: Int,
    val quote: String,
) {
    init {
        require(start >= 0) { "start must not be negative" }
        require(end >= start) { "end must not precede start" }
    }
}
