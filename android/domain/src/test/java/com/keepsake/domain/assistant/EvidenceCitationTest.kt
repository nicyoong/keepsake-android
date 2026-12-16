package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EvidenceCitationTest {
    private fun item(source: EvidenceSourceType = EvidenceSourceType.MACHINE_EXTRACTED) = EvidenceItem(
        id = "field:d1:f1", documentId = "d1", documentVersion = 2, documentTitle = "Policy A",
        kind = EvidenceKind.FIELD, snippet = "Expires on 2026-06-30", sourceType = source,
        confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, fieldId = "f1", pageNumber = 2, value = "2026-06-30",
    )

    @Test
    fun `a citation keeps document identity, page and source status`() {
        val citation = EvidenceCitations.citation("c1", item())
        assertEquals("d1", citation.documentId)
        assertEquals(2, citation.documentVersion)
        assertEquals(2, citation.pageNumber)
        assertEquals("field:d1:f1", citation.evidenceId)
        assertFalse(citation.isUserConfirmed)
        assertEquals("extracted automatically", EvidenceCitations.describeSource(item()))
        val confirmed = item(EvidenceSourceType.USER_CONFIRMED)
        assertEquals("confirmed by you", EvidenceCitations.describeSource(confirmed))
        assertEquals("inferred from relationships", EvidenceCitations.describeSource(item(EvidenceSourceType.INFERRED_RELATIONSHIP)))
    }
}
