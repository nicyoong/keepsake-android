package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractionIssue
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReviewStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class IntelligenceAnalysisMappingTest {
    private fun result(category: DocumentCategory = DocumentCategory.INVOICE) =
        DocumentIntelligence(
            documentId = "d1",
            category = category,
            categoryConfidence = Confidence.HIGH,
            categoryMethod = ExtractionMethod.RULE,
            reviewRequired = true,
            issues = listOf(
                ExtractionIssue("missing_total", IssueSeverity.REVIEW, "total_amount", "No total"),
            ),
            extractorVersion = "intelligence-1",
            extractionVersion = 2,
            updatedAt = 5_000L,
        )

    @Test
    fun `an analysis round trips its category issues and versions`() {
        val stored = result().toEntity(null).toDomain(emptyList(), emptyList(), emptyList())

        assertEquals(DocumentCategory.INVOICE, stored.category)
        assertEquals(Confidence.HIGH, stored.categoryConfidence)
        assertEquals(2, stored.extractionVersion)
        assertEquals("intelligence-1", stored.extractorVersion)
        assertEquals("missing_total", stored.issues.single().code)
        assertEquals(true, stored.reviewRequired)
    }
}
