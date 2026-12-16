package com.keepsake.domain.assistant
class FakeRetrievalRepository(private val items: List<EvidenceItem> = emptyList()) : AssistantRetrievalRepository {
    override suspend fun fields(accountId: String, query: FieldEvidenceQuery, excludedDocumentIds: Set<String>) =
        items.filter { it.documentId !in excludedDocumentIds }
    override suspend fun keyword(accountId: String, query: KeywordEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    override suspend fun semantic(accountId: String, query: SemanticEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    override suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    override suspend fun entities(accountId: String, query: EntityEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    override suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excludedDocumentIds: Set<String>) = emptyList<EvidenceItem>()
    override suspend fun documents(accountId: String, documentIds: List<String>, excludedDocumentIds: Set<String>) =
        items.filter { it.documentId in documentIds && it.documentId !in excludedDocumentIds }
}
