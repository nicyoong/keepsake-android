package com.keepsake.core.database

import com.keepsake.domain.assistant.AssistantRetrievalRepository
import com.keepsake.domain.assistant.ConflictEvidenceQuery
import com.keepsake.domain.assistant.EntityEvidenceQuery
import com.keepsake.domain.assistant.FieldEvidenceQuery
import com.keepsake.domain.assistant.KeywordEvidenceQuery
import com.keepsake.domain.assistant.SemanticEvidenceQuery
import com.keepsake.domain.assistant.TimelineEvidenceQuery

/** Device assistant retrieval over existing Room data, search index and stored embeddings. */
class RoomAssistantRetrievalRepository(
    private val structured: AssistantStructuredSource,
    private val text: AssistantTextSource,
    private val graph: AssistantGraphSource,
) : AssistantRetrievalRepository {
    override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>) =
        structured.fields(accountId, query, excludedDocumentIds)
    override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>) =
        text.keyword(accountId, query, excludedDocumentIds)
    override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>) =
        text.semantic(accountId, query, excludedDocumentIds)
    override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>) =
        graph.timeline(accountId, query, excludedDocumentIds)
    override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>) =
        graph.entities(accountId, query, excludedDocumentIds)
    override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>) =
        graph.conflicts(accountId, query, excludedDocumentIds)
    override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>) =
        structured.documents(accountId, documentIds, excludedDocumentIds, DOCUMENT_LIMIT)

    companion object {
        const val DOCUMENT_LIMIT = 20
    }
}
