package com.keepsake.core.database

import com.keepsake.domain.assistant.ConflictDetector
import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.EvidenceKind
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.assistant.RetrievalStrategy
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Maps Room rows to EvidenceItem values. Every evidence id points to a real stored record. */
object AssistantEvidenceMapper {
    private val CURRENCY = Regex("^[A-Z]{3}$")

    fun category(code: String?): DocumentCategory? = code?.let { DocumentCategory.fromCode(it) }

    fun confidence(raw: String?): Confidence =
        runCatching { Confidence.valueOf(raw.orEmpty().trim().uppercase()) }.getOrDefault(Confidence.UNVERIFIED)

    fun date(raw: String?): LocalDate? = raw?.trim()?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun documentDate(epoch: Long?): LocalDate? =
        epoch?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }

    fun field(row: FieldRow): EvidenceItem {
        val conf = confidence(row.confidence)
        val source = if (row.status != "MACHINE") EvidenceSourceType.USER_CONFIRMED else EvidenceSourceType.MACHINE_EXTRACTED
        val value = row.value.ifBlank { row.normalizedValue }
        val snippet = (row.evidenceText?.takeIf { it.isNotBlank() } ?: "${row.label}: $value").take(EvidenceItem.MAX_SNIPPET)
        val date = if (row.fieldName in ConflictDetector.DATE_FIELDS) date(row.normalizedValue) ?: date(row.value) else null
        return EvidenceItem(
            id = "field:${row.fieldId}", documentId = row.documentId, documentVersion = row.documentVersion.coerceAtLeast(1),
            documentTitle = row.documentTitle, kind = EvidenceKind.FIELD, snippet = snippet, sourceType = source,
            confidence = conf, verified = source == EvidenceSourceType.USER_CONFIRMED || conf == Confidence.HIGH,
            strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = if (source == EvidenceSourceType.USER_CONFIRMED) 1.0 else 0.75,
            fieldName = row.fieldName, fieldId = row.fieldId, pageNumber = row.pageNumber, chunkId = row.chunkId,
            value = value, normalizedValue = row.normalizedValue,
            currency = row.currency?.takeIf { CURRENCY.matches(it) }, date = date, category = category(row.category),
            documentDate = documentDate(row.documentCreatedAt), documentTimestamp = row.documentCreatedAt,
        )
    }

    fun document(row: DocumentRow): EvidenceItem = EvidenceItem(
        id = "document:${row.documentId}", documentId = row.documentId, documentVersion = row.version.coerceAtLeast(1),
        documentTitle = row.title, kind = EvidenceKind.DOCUMENT_SNAPSHOT,
        snippet = (row.summary?.takeIf { it.isNotBlank() } ?: row.title).take(EvidenceItem.MAX_SNIPPET),
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.MEDIUM, verified = false,
        strategy = RetrievalStrategy.KEYWORD_SEARCH, baseScore = 0.7, category = category(row.category),
        documentDate = documentDate(row.createdAt), documentTimestamp = row.createdAt,
    )
}
