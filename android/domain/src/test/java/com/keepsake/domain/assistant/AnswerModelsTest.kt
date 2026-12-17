package com.keepsake.domain.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerModelsTest {
    private fun citation(page: Int? = 2, version: Int = 1) = CitationRef(
        id = "c1", documentId = "d1", documentVersion = version, snippet = "Expires on 2026-06-30",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, sourceVerified = true, pageNumber = page,
    )

    @Test
    fun `a claim keeps its supporting citation ids`() {
        val claim = Claim("k1", "The policy expires on 30 June 2026", listOf("c1"))
        assertFalse(citation().isUserConfirmed)
        assertTrue(claim.citationIds.contains("c1"))
        assertTrue(runCatching { Claim("k1", "fact", listOf("c1", "c1")) }.isFailure)
    }

    @Test
    fun `citation identity, version and page are validated`() {
        assertTrue(runCatching { citation(page = 0) }.isFailure)
        assertTrue(runCatching { citation(version = 0) }.isFailure)
        assertTrue(runCatching { citation().copy(snippet = " ") }.isFailure)
    }
}
