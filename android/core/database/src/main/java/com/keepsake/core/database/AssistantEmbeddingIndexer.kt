package com.keepsake.core.database

import com.keepsake.domain.assistant.AiEmbeddingProvider
import com.keepsake.domain.assistant.EmbeddingVectors
import com.keepsake.domain.assistant.HashingEmbeddingProvider
import com.keepsake.domain.intelligence.DocumentCategory

/** Builds local embeddings for active chunks and removes vectors from old models. */
class AssistantEmbeddingIndexer(
    private val db: AppDatabase,
    private val embeddings: AiEmbeddingProvider = HashingEmbeddingProvider(),
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun reindex(accountId: String, skipCategories: Set<DocumentCategory> = SENSITIVE): Int {
        val scope = AssistantAccountScope(db.syncStateDao())
        if (!scope.allows(accountId)) return 0
        val dao = db.assistantRetrievalDao()
        dao.deleteOtherModels(embeddings.modelId)
        var indexed = 0
        for (doc in db.documentDao().all().filter { it.deletedAt == null }) {
            val category = db.documentAnalysisDao().byDocument(doc.id)?.category?.let { DocumentCategory.fromCode(it) }
            if (category != null && category in skipCategories) continue
            val chunks = db.chunkDao().byDocument(doc.id).filter { it.text.isNotBlank() }
            if (chunks.isEmpty()) continue
            val vectors = embeddings.embed(chunks.map { it.text.take(MAX_CHARS) })
            val now = clock()
            val rows = chunks.mapIndexedNotNull { index, chunk ->
                vectors.getOrNull(index)?.let { vector ->
                    AssistantEmbeddingEntity(chunk.id, accountId, doc.id, embeddings.modelId, vector.size, EmbeddingVectors.encode(vector), now)
                }
            }
            dao.saveEmbeddings(rows)
            indexed += rows.size
        }
        return indexed
    }

    companion object {
        private const val MAX_CHARS = 1200
        val SENSITIVE = setOf(DocumentCategory.IDENTITY, DocumentCategory.MEDICAL, DocumentCategory.FINANCIAL_STATEMENT)
    }
}
