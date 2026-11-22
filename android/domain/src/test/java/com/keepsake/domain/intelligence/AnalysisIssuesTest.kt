package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisIssuesTest {

    @Test
    fun `an ambiguous classification adds one review issue`() {
        val issues = classificationIssues(
            ClassificationResult(DocumentCategory.INVOICE, Confidence.LOW, ExtractionMethod.RULE, true),
        )
        assertEquals("classification_needs_review", issues.single().code)
        assertEquals(IssueSeverity.REVIEW, issues.single().severity)
    }

    @Test
    fun `a confident classification adds no issue`() {
        assertTrue(
            classificationIssues(
                ClassificationResult(DocumentCategory.INVOICE, Confidence.HIGH, ExtractionMethod.RULE, false),
            ).isEmpty(),
        )
    }
}
