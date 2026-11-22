package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class FieldSequenceTest {

    private fun field(name: String, value: String) = ExtractedField(
        id = "",
        documentId = "d1",
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = 0,
        value = value,
        normalizedValue = value,
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
    )

    @Test
    fun `exact repeats are removed and occurrences are numbered`() {
        val fields = assignFieldSequence(
            "d1",
            listOf(
                field(FieldNames.PARTY, "A"),
                field(FieldNames.PARTY, "B"),
                field(FieldNames.PARTY, "A"),
            ),
        )
        assertEquals(listOf("A", "B"), fields.map { it.value })
        assertEquals(listOf(1, 2), fields.map { it.sequence })
        assertEquals("d1:f:contract_party:2", fields.last().id)
    }

    @Test
    fun `different values for one field are both kept for validation`() {
        val fields = assignFieldSequence(
            "d1",
            listOf(field(FieldNames.TOTAL, "10.00"), field(FieldNames.TOTAL, "20.00")),
        )
        assertEquals(2, fields.size)
    }
}
