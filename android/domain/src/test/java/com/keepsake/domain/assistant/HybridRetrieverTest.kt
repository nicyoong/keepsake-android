package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridRetrieverTest {
    private fun item(id: String, strategy: RetrievalStrategy = RetrievalStrategy.STRUCTURED_FIELDS, field: String? = "total_amount") = EvidenceItem(
        id = id, documentId = "d1", documentVersion = 1, documentTitle = "Doc", kind = EvidenceKind.FIELD, snippet = "Total 100.00",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH, verified = true, strategy = strategy, baseScore = 1.0, fieldName = field)
    private class Fake(val items: Map<RetrievalStrategy, List<EvidenceItem>>) : AssistantRetrievalRepository {
        val calls = mutableListOf<String>()
        var failSemantic = false
        private fun record(name: String, strategy: RetrievalStrategy) = items[strategy].orEmpty().also { calls += name }
        override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>) = record("fields:$accountId", RetrievalStrategy.STRUCTURED_FIELDS)
        override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>) = record("keyword", RetrievalStrategy.KEYWORD_SEARCH)
        override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem> { if (failSemantic) error("down"); return record("semantic", RetrievalStrategy.SEMANTIC_SEARCH) }
        override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>) = record("timeline", RetrievalStrategy.TIMELINE)
        override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>) = record("entities", RetrievalStrategy.ENTITY_GRAPH)
        override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>) = record("conflicts", RetrievalStrategy.RECONCILIATION)
        override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>): List<EvidenceItem> = emptyList()
    }
    @Test
    fun `hybrid retrieval merges strategies, records failures and honors the limit`() = runTest {
        val repo = Fake(mapOf(RetrievalStrategy.STRUCTURED_FIELDS to listOf(item("f1"), item("f2", field = "due_date")), RetrievalStrategy.KEYWORD_SEARCH to listOf(item("k1", RetrievalStrategy.KEYWORD_SEARCH, null)))).apply { failSemantic = true }
        val plan = RetrievalPlan(AssistantIntent.DOCUMENT_SEARCH, listOf(RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.KEYWORD_SEARCH, RetrievalStrategy.SEMANTIC_SEARCH), QueryParameters(categories = setOf(DocumentCategory.INVOICE), searchText = "vehicle", limit = 2), "test", limit = 2)
        val result = HybridRetriever(repo).retrieve("acct-a", plan, excludedDocumentIds = setOf("secret"))
        assertEquals(2, result.items.size)
        assertEquals(setOf(RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.KEYWORD_SEARCH), result.strategiesUsed)
        assertEquals(listOf("fields:acct-a"), repo.calls.filter { it.startsWith("fields:") })
        assertTrue(result.gaps.contains("retrieval_failed:SEMANTIC_SEARCH"))
    }
    @Test
    fun `latest only keeps the newest document and comparison adds a second document`() = runTest {
        val older = item("old", field = "total").copy(documentTimestamp = 1L)
        val newer = item("new", field = "total").copy(documentId = "d2", documentTimestamp = 9L)
        val latestPlan = RetrievalPlan(AssistantIntent.DOCUMENT_SEARCH, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(latestOnly = true), "latest")
        val latest = HybridRetriever(Fake(mapOf(RetrievalStrategy.STRUCTURED_FIELDS to listOf(older, newer)))).retrieve("acct-a", latestPlan)
        assertEquals(listOf("new"), latest.items.map { it.id })
        val comparePlan = RetrievalPlan(AssistantIntent.COMPARISON, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(categories = setOf(DocumentCategory.INSURANCE), documentIds = listOf("d1")), "compare")
        val compare = HybridRetriever(Fake(mapOf(RetrievalStrategy.STRUCTURED_FIELDS to listOf(older, newer)))).retrieve("acct-a", comparePlan)
        assertEquals(setOf("d1", "d2"), compare.items.map { it.documentId }.toSet())
    }
}
