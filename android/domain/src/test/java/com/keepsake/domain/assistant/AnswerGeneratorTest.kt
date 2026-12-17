package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerGeneratorTest {
    private fun item(id: String, page: Int = 1) = EvidenceItem(
        id = id, documentId = "d1", documentVersion = 1, documentTitle = "Policy A", kind = EvidenceKind.FIELD,
        snippet = "Expires on 2026-06-30", sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH,
        verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0, pageNumber = page,
    )

    @Test
    fun `citation ids are stable and reused for repeated evidence`() {
        val citations = CitationSet()
        val first = citations.idFor(item("e1"))
        val repeated = citations.idFor(item("e1"))
        val second = citations.idFor(item("e2"))
        assertEquals(first, repeated)
        assertEquals("c1", first)
        assertEquals("c2", second)
        assertEquals(2, citations.count)
        assertEquals("[1]", citations.marker(first))
        assertEquals("e1", citations.refs.first().evidenceId)
    }
}
