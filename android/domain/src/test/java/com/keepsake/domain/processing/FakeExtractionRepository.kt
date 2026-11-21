package com.keepsake.domain.processing

import com.keepsake.core.model.Chunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** In-memory extraction store used by processing tests. */
internal class FakeExtractionRepository : ExtractionRepository {
    var pages: List<PageText> = emptyList()
    var chunks: List<Chunk> = emptyList()
    var failReplace = false
    var replaceCalls = 0

    override fun observePages(documentId: String): Flow<List<PageText>> = flowOf(pages)

    override fun observeChunks(documentId: String): Flow<List<Chunk>> = flowOf(chunks)

    override suspend fun pages(documentId: String): List<PageText> = pages

    override suspend fun chunks(documentId: String): List<Chunk> = chunks

    override suspend fun replaceAll(
        documentId: String,
        pages: List<PageText>,
        chunks: List<Chunk>,
        at: Long,
    ): Boolean {
        replaceCalls++
        if (failReplace) throw IllegalStateException("database unavailable")
        this.pages = pages
        this.chunks = chunks
        return true
    }
}
