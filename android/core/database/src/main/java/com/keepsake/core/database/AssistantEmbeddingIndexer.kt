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
            indexed += indexDocument(accountId, doc.id, skipCategories)
        }
        return indexed
    }

    suspend fun reindexDocument(accountId: String, documentId: String, skipCategories: Set<DocumentCategory> = SENSITIVE): Int {
        if (!AssistantAccountScope(db.syncStateDao()).allows(accountId)) return 0
        return indexDocument(accountId, documentId, skipCategories)
    }

    private suspend fun indexDocument(accountId: String, documentId: String, skipCategories: Set<DocumentCategory>): Int {
        val dao = db.assistantRetrievalDao()
        val doc = db.documentDao().byId(documentId)
        val category = db.documentAnalysisDao().byDocument(documentId)?.category?.let { DocumentCategory.fromCode(it) }
        if (doc == null || doc.deletedAt != null || (category != null && category in skipCategories)) {
            dao.deleteEmbeddings(documentId, embeddings.modelId)
            return 0
        }
        val chunks = db.chunkDao().byDocument(documentId).filter { it.text.isNotBlank() }
        if (chunks.isEmpty()) return 0
        val vectors = embeddings.embed(chunks.map { it.text.take(MAX_CHARS) })
        val now = clock()
        val rows = chunks.mapIndexedNotNull { index, chunk ->
            vectors.getOrNull(index)?.let { vector ->
                AssistantEmbeddingEntity(chunk.id, accountId, doc.id, embeddings.modelId, vector.size, EmbeddingVectors.encode(vector), now)
            }
        }
        dao.saveEmbeddings(rows)
        return rows.size
    }

    companion object {
        private const val MAX_CHARS = 1200
        val SENSITIVE = setOf(DocumentCategory.IDENTITY, DocumentCategory.MEDICAL, DocumentCategory.FINANCIAL_STATEMENT)
    }
}
