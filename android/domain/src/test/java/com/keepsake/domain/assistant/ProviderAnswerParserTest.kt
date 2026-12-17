package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderAnswerParserTest {
    private val parser = ProviderAnswerParser()
    private val citation = CitationRef(
        "c1", "d1", 1, "Expires on 2026-06-30", EvidenceSourceType.MACHINE_EXTRACTED, true,
        pageNumber = 1, evidenceId = "field:d1:f1",
    )

    @Test
    fun `a valid structured provider answer is parsed with its citations`() {
        val text = """{"answer":"It expires on 30 June 2026 [1].","claims":[{"text":"Expires 2026-06-30","citationIds":["c1"],"confidence":"HIGH"}],"missingInformation":[],"followUps":["Show the document"],"unknown":1}"""
        val answer = parser.parse(text, listOf(citation))
        assertEquals(AnswerStatus.GROUNDED, answer?.status)
        assertEquals("c1", answer?.claims?.single()?.citationIds?.single())
        assertTrue(answer?.citations?.single()?.sourceVerified == true)
    }

    @Test
    fun `malformed, missing citation or fabricated citation output is rejected`() {
        assertNull(parser.parse("not json", listOf(citation)))
        assertNull(parser.parse("""{"answer":"fact","claims":[{"text":"fact","citationIds":[]}]}""", listOf(citation)))
        assertNull(parser.parse("""{"answer":"fact","claims":[{"text":"fact","citationIds":["c9"]}]}""", listOf(citation)))
        assertNull(parser.parse("""{"answer":"","claims":[{"text":"fact","citationIds":["c1"]}]}""", listOf(citation)))
    }
}
