package com.keepsake.core.database
import com.keepsake.domain.assistant.ConflictDetector
import com.keepsake.domain.assistant.ConflictEvidenceQuery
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
    suspend fun conflicts(accountId: String, query: ConflictEvidenceQuery, excluded: Set<String>): List<EvidenceItem> {
        if (!scope.allows(accountId)) return emptyList()
        val ids = query.documentIds.filter { it !in excluded }.distinct()
        if (ids.isEmpty()) return emptyList()
        val rows = dao.findings(ids, ids.size, query.limit).filter { it.leftDocumentId !in excluded && it.rightDocumentId !in excluded }
        return rows.flatMap { row -> listOf(findingItem(row, true), findingItem(row, false)) }.take(query.limit * 2)
    }
    private fun findingItem(row: ConflictRow, left: Boolean): EvidenceItem {
        val docId = if (left) row.leftDocumentId else row.rightDocumentId
        val title = if (left) row.leftTitle else row.rightTitle
        val fieldId = if (left) row.leftFieldId else row.rightFieldId
        val value = if (left) row.leftValue else row.rightValue
        val currency = (if (left) row.leftCurrency else row.rightCurrency)?.takeIf { CURRENCY.matches(it) }
        val createdAt = if (left) row.leftCreatedAt else row.rightCreatedAt
        val category = AssistantEvidenceMapper.category(if (left) row.leftCategory else row.rightCategory)
        val snippet = "${row.message}: $title states $value${currency?.let { " $it" }.orEmpty()}".take(EvidenceItem.MAX_SNIPPET)
        return EvidenceItem(
            id = "finding:${row.findingId}:${if (left) "left" else "right"}", documentId = docId,
            documentVersion = (if (left) row.leftVersion else row.rightVersion).coerceAtLeast(1), documentTitle = title,
            kind = EvidenceKind.FIELD, snippet = snippet, sourceType = EvidenceSourceType.MACHINE_EXTRACTED,
            confidence = Confidence.MEDIUM, verified = false, strategy = RetrievalStrategy.RECONCILIATION, baseScore = 0.8,
            fieldName = row.fieldName, fieldId = fieldId, value = value, currency = currency,
            date = if (row.fieldName in ConflictDetector.DATE_FIELDS) AssistantEvidenceMapper.date(value) else null,
            category = category, documentDate = AssistantEvidenceMapper.documentDate(createdAt), documentTimestamp = createdAt)
    }
    companion object {
        private const val NONE = "__none__"
        private val CONFIRMED = setOf("CONFIRMED", "CORRECTED", "USER")
        private val CURRENCY = Regex("^[A-Z]{3}$")
    }
}
