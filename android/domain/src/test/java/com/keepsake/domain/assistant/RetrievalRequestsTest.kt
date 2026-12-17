package com.keepsake.domain.assistant

import org.junit.Assert.assertTrue
import org.junit.Test

class RetrievalRequestsTest {
    @Test
    fun `retrieval requests reject unbounded or unsafe values`() {
        assertTrue(runCatching { FieldEvidenceQuery(fieldNames = setOf("total; DROP TABLE")) }.isFailure)
        assertTrue(runCatching { FieldEvidenceQuery(limit = 51) }.isFailure)
        assertTrue(runCatching { FieldEvidenceQuery(documentIds = listOf("")) }.isFailure)
        assertTrue(runCatching { KeywordEvidenceQuery(" ") }.isFailure)
        assertTrue(runCatching { SemanticEvidenceQuery("x".repeat(201)) }.isFailure)
    }

    @Test
    fun `timeline, entity and conflict requests validate their bounds`() {
        val from = java.time.LocalDate.of(2026, 2, 1)
        assertTrue(runCatching {
            TimelineEvidenceQuery(from = from, to = from.minusDays(1))
        }.isFailure)
        assertTrue(runCatching { EntityEvidenceQuery("x".repeat(121)) }.isFailure)
        assertTrue(runCatching { ConflictEvidenceQuery(emptySet(), limit = 0) }.isFailure)
    }
}
