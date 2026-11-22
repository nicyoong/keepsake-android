package com.keepsake.core.database

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import org.junit.Assert.assertEquals
import org.junit.Test

class IntelligenceFieldMappingTest {
    private val field = ExtractedField(
        id = "d1:f:total_amount:1",
        documentId = "d1",
        name = "total_amount",
        label = "Total amount",
        sequence = 1,
        value = "1,250.00",
        normalizedValue = "1250.00",
        currency = "MYR",
        confidence = Confidence.HIGH,
        method = ExtractionMethod.PATTERN,
        evidence = Evidence(2, "d1:c1", 3, 17, "Total RM 1,250.00"),
        extractionVersion = 3,
    )

    @Test fun `a field keeps its evidence and normalized value`() {
        val stored = field.toEntity(9_000L).toDomain()

        assertEquals(field.value, stored.value)
        assertEquals("1250.00", stored.normalizedValue)
        assertEquals(2, stored.evidence?.pageNumber)
        assertEquals("d1:c1", stored.evidence?.chunkId)
        assertEquals(3, stored.evidence?.start)
        assertEquals("Total RM 1,250.00", stored.evidence?.quote)
        assertEquals(3, stored.extractionVersion)
    }

    @Test fun `a field without evidence stays unverified`() {
        val stored = field.copy(evidence = null, confidence = Confidence.UNVERIFIED)
            .toEntity(9_000L)
            .toDomain()

        assertEquals(null, stored.evidence)
        assertEquals(Confidence.UNVERIFIED, stored.confidence)
    }
}
