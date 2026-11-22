package com.keepsake.core.database
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.RecognizedEntity
import com.keepsake.domain.intelligence.ReviewStatus
internal fun DocumentIntelligence.toEntity(existing: DocumentAnalysisEntity?) =
    DocumentAnalysisEntity(
        documentId = documentId,
        category = if (existing?.isUserCategory == true) existing.category else category.name,
        categoryConfidence = if (existing?.isUserCategory == true) {
            existing.categoryConfidence
        } else {
            categoryConfidence.name
        },
        categoryMethod = if (existing?.isUserCategory == true) {
            existing.categoryMethod
        } else {
            categoryMethod.name
        },
        categoryStatus = if (existing?.isUserCategory == true) {
            existing.categoryStatus
        } else {
            categoryStatus.name
        },
        reviewRequired = if (existing?.isUserCategory == true) existing.reviewRequired else reviewRequired,
        issuesJson = issues.toIssuesJson(),
        extractorVersion = extractorVersion,
        extractionVersion = extractionVersion,
        createdAt = existing?.createdAt ?: updatedAt,
        updatedAt = updatedAt,
    )
private val DocumentAnalysisEntity.isUserCategory: Boolean
    get() = categoryStatus != ReviewStatus.MACHINE.name
internal fun DocumentAnalysisEntity.toDomain(
    fields: List<ExtractedField>,
    events: List<ExtractedEvent>,
    entities: List<RecognizedEntity>,
) = DocumentIntelligence(
    documentId = documentId,
    category = DocumentCategory.fromCode(category) ?: DocumentCategory.UNKNOWN,
    categoryConfidence = Confidence.entries.firstOrNull { it.name == categoryConfidence }
        ?: Confidence.UNVERIFIED,
    categoryMethod = ExtractionMethod.entries.firstOrNull { it.name == categoryMethod }
        ?: ExtractionMethod.RULE,
    categoryStatus = ReviewStatus.entries.firstOrNull { it.name == categoryStatus }
        ?: ReviewStatus.MACHINE,
    reviewRequired = reviewRequired,
    fields = fields,
    events = events,
    entities = entities,
    issues = decodeIssues(issuesJson),
    extractorVersion = extractorVersion,
    extractionVersion = extractionVersion,
    updatedAt = updatedAt,
)
