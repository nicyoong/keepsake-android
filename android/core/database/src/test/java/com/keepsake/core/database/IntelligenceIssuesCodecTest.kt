package com.keepsake.core.database

import com.keepsake.domain.intelligence.ExtractionIssue
import com.keepsake.domain.intelligence.IssueSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceIssuesCodecTest {
    @Test
    fun `issues keep their code severity and field`() {
        val issues = listOf(
            ExtractionIssue("date_ambiguous", IssueSeverity.REVIEW, "document_date", "Check date"),
            ExtractionIssue("missing_total", IssueSeverity.WARNING, null, "No total"),
        )

        val decoded = decodeIssues(issues.toIssuesJson())

        assertEquals(issues, decoded)
    }

    @Test
    fun `unreadable issue json yields no issues`() {
        assertTrue(decodeIssues("not json").isEmpty())
    }
}
