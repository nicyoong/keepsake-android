package com.keepsake.domain.assistant

/** Account scoped reads over the existing search, field, timeline, graph and conflict stores. */
interface AssistantRetrievalRepository {
    suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>): List<EvidenceItem>
    suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>): List<EvidenceItem>
}

/** Enforces account ownership before any retrieval call reaches the data layer. */
class AccountScopedRetrieval(
    private val delegate: AssistantRetrievalRepository,
    private val activeAccountId: suspend () -> String,
) : AssistantRetrievalRepository {
    private suspend fun allowed(accountId: String): Boolean =
        accountId.isNotBlank() && accountId == activeAccountId()

    override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.fields(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.keyword(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.semantic(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.timeline(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.entities(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.conflicts(accountId, query, excludedDocumentIds) else emptyList()

    override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>) =
        if (allowed(accountId)) delegate.documents(accountId, documentIds, excludedDocumentIds) else emptyList()
}
