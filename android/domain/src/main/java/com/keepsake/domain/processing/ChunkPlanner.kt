package com.keepsake.domain.processing

import com.keepsake.core.model.Chunk

/**
 * Turns extracted pages into stored chunks. Chunk ids are derived from the document id
 * and the chunk index, so reprocessing the same text produces the same ids and retries
 * cannot leave a second set behind.
 */
class ChunkPlanner(
    private val chunker: TextChunker = TextChunker(ProcessingLimits.chunkConfig),
    private val maxChunks: Int = ProcessingLimits.MAX_CHUNKS,
) {
    fun plan(documentId: String, document: ExtractedDocument, at: Long): List<Chunk> {
        val chunks = ArrayList<Chunk>()
        for (page in document.pages) {
            for (draft in chunker.chunk(page)) {
                if (chunks.size >= maxChunks) return chunks
                val index = chunks.size
                chunks.add(
                    Chunk(
                        id = "$documentId:c$index",
                        documentId = documentId,
                        seq = index,
                        page = draft.pageNumber,
                        section = null,
                        text = draft.text,
                        charStart = draft.startOffset,
                        charEnd = draft.endOffset,
                        createdAt = at,
                    ),
                )
            }
        }
        return chunks
    }
}
