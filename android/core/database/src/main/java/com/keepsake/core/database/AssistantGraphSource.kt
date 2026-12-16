package com.keepsake.core.database
import com.keepsake.domain.assistant.EntityEvidenceQuery
import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.EvidenceKind
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.assistant.RetrievalStrategy
import com.keepsake.domain.assistant.TimelineEvidenceQuery
import com.keepsake.domain.intelligence.Confidence
/** Timeline, entity and graph evidence read from Room with account isolation. */
class AssistantGraphSource(private val dao: AssistantGraphDao, private val scope: AssistantAccountScope) {
    suspend fun timeline(accountId: String, query: TimelineEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val categories = query.categories.map { it.name }.ifEmpty { listOf(NONE) }
        return dao.events(categories, query.categories.size, query.from, query.to, query.limit).mapNotNull { row ->
            val docId = row.documentId ?: return@mapNotNull null
            if (docId in excluded) return@mapNotNull null
            val confirmed = row.verificationStatus in CONFIRMED
            val confidence = AssistantEvidenceMapper.confidence(row.confidence)
            val snippet = (row.evidenceText?.takeIf { it.isNotBlank() } ?: row.description?.takeIf { it.isNotBlank() } ?: row.title).take(EvidenceItem.MAX_SNIPPET)
            EvidenceItem(
                id = "event:${row.eventId}", documentId = docId, documentVersion = (row.documentVersion ?: 1).coerceAtLeast(1),
                documentTitle = row.documentTitle ?: "Document", kind = EvidenceKind.TIMELINE_EVENT, snippet = snippet,
                sourceType = if (confirmed) EvidenceSourceType.USER_CONFIRMED else EvidenceSourceType.MACHINE_EXTRACTED,
                confidence = confidence, verified = confirmed || confidence == Confidence.HIGH, strategy = RetrievalStrategy.TIMELINE,
                baseScore = 0.85, pageNumber = row.evidencePage, chunkId = row.evidenceChunkId,
                date = AssistantEvidenceMapper.date(row.eventDate), category = AssistantEvidenceMapper.category(row.category),
                documentDate = AssistantEvidenceMapper.documentDate(row.documentCreatedAt), documentTimestamp = row.documentCreatedAt ?: 0L)
        }
    }
    suspend fun entities(accountId: String, query: EntityEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val clean = query.name.lowercase().filter { it.isLetterOrDigit() || it == ' ' }.trim()
        if (clean.isBlank()) return emptyList()
        val pattern = "%$clean%"
        val mentions = dao.entities(pattern, query.limit).filter { it.documentId !in excluded }.map { row ->
            EvidenceItem(
                id = "entity:${row.entityId}:${row.documentId}", documentId = row.documentId,
                documentVersion = row.documentVersion.coerceAtLeast(1), documentTitle = row.documentTitle,
                kind = EvidenceKind.ENTITY, snippet = "Entity ${row.canonicalName} is mentioned in ${row.documentTitle}",
                sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.MEDIUM, verified = false,
                strategy = RetrievalStrategy.ENTITY_GRAPH, baseScore = 0.7, entityId = row.entityId, relatedDocumentId = row.documentId,
                category = AssistantEvidenceMapper.category(row.category), documentDate = AssistantEvidenceMapper.documentDate(row.documentCreatedAt),
                documentTimestamp = row.documentCreatedAt)
        }
        val relations = dao.relationships(pattern, query.limit).filter { it.documentId !in excluded }.map { row ->
            val verified = row.verificationStatus in CONFIRMED
            val snippet = (row.evidenceQuote?.takeIf { it.isNotBlank() } ?: row.description?.takeIf { it.isNotBlank() } ?: row.relationType).take(EvidenceItem.MAX_SNIPPET)
            EvidenceItem(
                id = "relationship:${row.relationshipId}", documentId = row.documentId, documentVersion = row.documentVersion.coerceAtLeast(1),
                documentTitle = row.documentTitle, kind = EvidenceKind.GRAPH_RELATIONSHIP, snippet = snippet,
                sourceType = EvidenceSourceType.INFERRED_RELATIONSHIP, confidence = Confidence.MEDIUM, verified = verified,
                strategy = RetrievalStrategy.ENTITY_GRAPH, baseScore = 0.65, pageNumber = row.evidencePage,
                relatedDocumentId = row.documentId, category = AssistantEvidenceMapper.category(row.category),
                documentDate = AssistantEvidenceMapper.documentDate(row.documentCreatedAt), documentTimestamp = row.documentCreatedAt)
        }
        return (mentions + relations).distinctBy { it.id }.take(query.limit)
    }
    companion object {
        private const val NONE = "__none__"
        private val CONFIRMED = setOf("CONFIRMED", "CORRECTED", "USER")
    }
}
