package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractPartyExtractorTest {

    private fun parties(text: String): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return ContractPartyExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.CONTRACT))
    }

    @Test
    fun `both parties in a between clause are extracted`() {
        val fields = parties(
            "This agreement is between Example Design Studio and Northwind Supply Sdn Bhd.",
        )
        assertEquals(
            listOf("Example Design Studio", "Northwind Supply Sdn Bhd"),
            fields.map { it.value },
        )
        assertTrue(fields.all { it.evidence?.quote?.contains("between") == true })
    }

    @Test
    fun `a party label is used when no between clause exists`() {
        val fields = parties("Party: Example Design Studio")
        assertEquals(listOf("Example Design Studio"), fields.map { it.value })
    }
}
