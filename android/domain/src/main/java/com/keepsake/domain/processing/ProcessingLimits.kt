package com.keepsake.domain.processing

/**
 * Bounds that keep one processing run inside a background work budget. A document with
 * more pages than [MAX_PAGES] is extracted up to the limit and reported for review, and
 * OCR runs on at most [MAX_OCR_PAGES] pages per run.
 */
object ProcessingLimits {
    const val MAX_PAGES = 500
    const val MAX_OCR_PAGES = 200
    const val MAX_CHUNKS = 20_000
    const val MAX_RENDER_WIDTH = 1_600
    const val MAX_IMAGE_PIXELS = 40_000_000L

    val chunkConfig = ChunkConfig()
}
