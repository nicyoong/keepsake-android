package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceRankingTest {
    private fun item(
        id: String,
        document: String = "d1",
        version: Int = 1,
        source: EvidenceSourceType = EvidenceSourceType.MACHINE_EXTRACTED,
        strategy: RetrievalStrategy = RetrievalStrategy.STRUCTURED_FIELDS,
        score: Double = 1.0,
        field: String? = "total_amount",
    ) = EvidenceItem(
        id = id, documentId = document, documentVersion = version, documentTitle = "Doc $document",
        kind = EvidenceKind.FIELD, snippet = "Total 100.00", sourceType = source,
        confidence = Confidence.HIGH, verified = true, strategy = strategy, baseScore = score, fieldName = field,
    )

    @Test
    fun `duplicate ids collapse and the newest document version wins`() {
        val ranked = EvidenceRanking.rank(
            listOf(item("old", version = 1), item("new", version = 2), item("same", version = 1)),
            10,
        )
        assertEquals(listOf("new"), ranked.map { it.id })
    }

    @Test
    fun `confirmed evidence outranks machine evidence and limits apply`() {
        val ranked = EvidenceRanking.rank(
            listOf(
                item("machine", field = "a"),
                item("confirmed", field = "b", source = EvidenceSourceType.USER_CONFIRMED),
                item("other", document = "d2", field = "c"),
            ),
            limit = 2,
        )
        assertEquals("confirmed", ranked.first().id)
        assertEquals(2, ranked.size)
        assertTrue(EvidenceRanking.score(item("c", source = EvidenceSourceType.USER_CONFIRMED)) >
            EvidenceRanking.score(item("m")))
    }
}
