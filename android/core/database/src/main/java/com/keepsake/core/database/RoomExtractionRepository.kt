package com.keepsake.core.database

import com.keepsake.core.model.Chunk
import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.processing.PageText
import com.keepsake.domain.processing.TextSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomExtractionRepository @Inject constructor(
    private val database: AppDatabase,
    private val pages: ExtractedPageDao,
    private val chunks: ChunkDao,
) : ExtractionRepository {

    override fun observePages(documentId: String): Flow<List<PageText>> =
        pages.observeByDocument(documentId).map { stored -> stored.map { it.toPageText() } }

    override fun observeChunks(documentId: String): Flow<List<Chunk>> =
        chunks.observeByDocument(documentId).map { stored -> stored.map { it.toChunk() } }

    override suspend fun pages(documentId: String): List<PageText> =
        pages.byDocument(documentId).map { it.toPageText() }

    override suspend fun chunks(documentId: String): List<Chunk> =
        chunks.byDocument(documentId).map { it.toChunk() }

    override suspend fun replaceAll(
        documentId: String,
        pages: List<PageText>,
        chunks: List<Chunk>,
        at: Long,
    ): Boolean {
        database.writeTransaction {
            this.pages.deleteForDocument(documentId)
            this.chunks.deleteForDocument(documentId)
            this.pages.insertAll(pages.map { it.toEntity(documentId, at) })
            this.chunks.insertAll(chunks.map { it.toEntity() })
        }
        return true
    }
}

private fun PageText.toEntity(documentId: String, at: Long) = ExtractedPageEntity(
    id = "$documentId:page:$pageNumber",
    documentId = documentId,
    pageNumber = pageNumber,
    text = text,
    source = source.name,
    confidence = confidence,
    createdAt = at,
)

private fun Chunk.toEntity() = TextChunkEntity(
    id = id,
    documentId = documentId,
    seq = seq,
    page = page,
    section = section,
    text = text,
    charStart = charStart,
    charEnd = charEnd,
    embeddingModel = embeddingModel,
    createdAt = createdAt,
)

private fun TextChunkEntity.toChunk() = Chunk(
    id = id,
    documentId = documentId,
    seq = seq,
    page = page,
    section = section,
    text = text,
    charStart = charStart,
    charEnd = charEnd,
    embeddingModel = embeddingModel,
    createdAt = createdAt,
)

private fun ExtractedPageEntity.toPageText() = PageText(
    pageNumber = pageNumber,
    text = text,
    source = TextSource.valueOf(source),
    confidence = confidence,
)
