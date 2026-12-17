package com.keepsake.core.database

import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.EvidenceKind
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.assistant.AiEmbeddingProvider
import com.keepsake.domain.assistant.EmbeddingVectors
import com.keepsake.domain.assistant.KeywordEvidenceQuery
import com.keepsake.domain.assistant.RetrievalStrategy
import com.keepsake.domain.assistant.SemanticEvidenceQuery
import com.keepsake.domain.assistant.EvidenceSourceType as SourceType
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRepository
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchFilter

/** Keyword evidence read from the existing full text search index. */
class AssistantTextSource(
    private val search: SearchRepository,
    private val dao: AssistantRetrievalDao,
    private val embeddings: AiEmbeddingProvider,
    private val scope: AssistantAccountScope,
) {
    suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val parsed = SearchQueryParser.parse(query.text) as? ParsedSearchQuery.Valid ?: return emptyList()
        val page = runCatching {
            search.search(SearchRequest(parsed, SearchFilter(), query.limit.coerceAtMost(SearchRequest.MAX_LIMIT)))
        }.getOrNull() ?: return emptyList()
        val results = page.results.filter { it.documentId !in excluded }.take(query.limit)
        if (results.isEmpty()) return emptyList()
        val ids = results.map { it.documentId }.distinct()
        val docs = dao.documents(ids, ids.size, ids.size).associateBy { it.documentId }
        return results.mapNotNull { result ->
            val doc = docs[result.documentId] ?: return@mapNotNull null
            val category = AssistantEvidenceMapper.category(doc.category)
            if (query.categories.isNotEmpty() && category !in query.categories) return@mapNotNull null
            val snippet = result.snippet.plainText.ifBlank { result.title }.take(EvidenceItem.MAX_SNIPPET)
            EvidenceItem(
                id = "text:${result.documentId}:${result.chunkId ?: result.page ?: "doc"}",
                documentId = result.documentId, documentVersion = doc.version.coerceAtLeast(1),
                documentTitle = doc.title, kind = EvidenceKind.TEXT_MATCH, snippet = snippet,
                sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.MEDIUM, verified = false,
                strategy = RetrievalStrategy.KEYWORD_SEARCH, baseScore = 0.8,
                pageNumber = result.page, chunkId = result.chunkId, category = category,
                documentDate = AssistantEvidenceMapper.documentDate(doc.createdAt), documentTimestamp = doc.createdAt,
            )
        }
    }

    suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val vector = runCatching { embeddings.embed(listOf(query.text)).firstOrNull() }.getOrNull() ?: return emptyList()
        val rows = dao.embeddings(embeddings.modelId, MAX_EMBEDDINGS)
        val scored = rows.filter { row ->
            row.documentId !in excluded &&
                (query.categories.isEmpty() || AssistantEvidenceMapper.category(row.category) in query.categories)
        }.mapNotNull { row ->
            val stored = EmbeddingVectors.decode(row.vectorJson) ?: return@mapNotNull null
            row to EmbeddingVectors.cosine(vector, stored)
        }.sortedByDescending { it.second }.take(query.limit)
        return scored.map { (row, score) ->
            val snippet = row.text.trim().ifBlank { row.documentTitle }.take(EvidenceItem.MAX_SNIPPET)
            EvidenceItem(
                id = "semantic:${row.documentId}:${row.chunkId}", documentId = row.documentId,
                documentVersion = row.documentVersion.coerceAtLeast(1), documentTitle = row.documentTitle,
                kind = EvidenceKind.TEXT_MATCH, snippet = snippet, sourceType = SourceType.MACHINE_EXTRACTED,
                confidence = Confidence.MEDIUM, verified = false, strategy = RetrievalStrategy.SEMANTIC_SEARCH,
                baseScore = score.coerceIn(0.0, 1.0), pageNumber = row.page, chunkId = row.chunkId,
                category = AssistantEvidenceMapper.category(row.category),
                documentDate = AssistantEvidenceMapper.documentDate(row.documentCreatedAt), documentTimestamp = row.documentCreatedAt,
            )
        }
    }

    companion object {
        private const val MAX_EMBEDDINGS = 2000
    }
}
