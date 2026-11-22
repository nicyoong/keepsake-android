package com.keepsake.domain.intelligence

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentIntelligenceTest {

    private fun intelligence(
        fields: List<ExtractedField> = emptyList(),
        issues: List<ExtractionIssue> = emptyList(),
        review: Boolean = false,
    ) = DocumentIntelligence(
        documentId = "d1",
        category = DocumentCategory.INVOICE,
        categoryConfidence = Confidence.HIGH,
        categoryMethod = ExtractionMethod.RULE,
        reviewRequired = review,
        fields = fields,
        issues = issues,
        extractorVersion = "intelligence-1",
        extractionVersion = 1,
        updatedAt = 10L,
    )

    private fun field(status: ReviewStatus) = ExtractedField(
        id = "d1:f:total_amount:1",
        documentId = "d1",
        name = FieldNames.TOTAL,
        label = "Total",
        sequence = 1,
        value = "1250.00",
        normalizedValue = "1250.00",
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
        status = status,
    )

    @Test
    fun `high confidence machine values do not force review`() {
        assertFalse(intelligence(listOf(field(ReviewStatus.MACHINE))).needsReview)
    }

    @Test
    fun `an uncertain field asks for review`() {
        assertTrue(intelligence(listOf(field(ReviewStatus.UNCERTAIN))).needsReview)
    }

    @Test
    fun `a review issue or flagged classification asks for review`() {
        assertTrue(
            intelligence(
                issues = listOf(ExtractionIssue("dates", IssueSeverity.REVIEW, null, "Ambiguous")),
            ).needsReview,
        )
        assertTrue(intelligence(review = true).needsReview)
    }
}
