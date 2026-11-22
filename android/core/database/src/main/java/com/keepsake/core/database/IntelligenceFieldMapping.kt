package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.ReviewStatus

internal fun ExtractedField.toEntity(at: Long) = ExtractedFieldEntity(
    id = id,
    documentId = documentId,
    fieldName = name,
    label = label,
    sequence = sequence,
    value = value,
    normalizedValue = normalizedValue,
    currency = currency,
    confidence = confidence.name,
    method = method.name,
    status = status.name,
    pageNumber = evidence?.pageNumber,
    chunkId = evidence?.chunkId,
    startOffset = evidence?.start,
    endOffset = evidence?.end,
    evidenceText = evidence?.quote,
    extractionVersion = extractionVersion,
    createdAt = at,
    updatedAt = at,
)

internal fun ExtractedFieldEntity.toDomain() = ExtractedField(
    id = id,
    documentId = documentId,
    name = fieldName,
    label = label,
    sequence = sequence,
    value = value,
    normalizedValue = normalizedValue,
    currency = currency,
    confidence = Confidence.entries.firstOrNull { it.name == confidence } ?: Confidence.UNVERIFIED,
    method = ExtractionMethod.entries.firstOrNull { it.name == method } ?: ExtractionMethod.RULE,
    status = ReviewStatus.entries.firstOrNull { it.name == status } ?: ReviewStatus.MACHINE,
    evidence = evidence(),
    extractionVersion = extractionVersion,
)

private fun ExtractedFieldEntity.evidence(): Evidence? {
    val chunk = chunkId ?: return null
    val start = startOffset ?: return null
    val end = endOffset ?: return null
    val quote = evidenceText ?: return null
    return Evidence(pageNumber, chunk, start, end, quote)
}
