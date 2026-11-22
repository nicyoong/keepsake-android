package com.keepsake.core.database

import com.keepsake.core.model.EntityKind
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.RecognizedEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class IntelligenceEntityMappingTest {
    private val entity = RecognizedEntity(
        kind = EntityKind.ORG,
        surface = "Example Insurance Berhad",
        normalizedName = "example insurance berhad",
        mentions = 3,
        confidence = Confidence.HIGH,
    )

    @Test
    fun `an entity keeps its canonical name and stable id`() {
        val record = entity.toRecord(null, 1_000L)

        assertEquals("org:example insurance berhad", record.id)
        assertEquals("Example Insurance Berhad", record.canonicalName)
        assertEquals("ORG", record.entityType)
        assertEquals(0.9f, record.confidence)
    }

    @Test
    fun `a stored entity maps back with its mention count`() {
        val stored = entity.toRecord(null, 1_000L).toDomain(mentions = 3)

        assertEquals(EntityKind.ORG, stored.kind)
        assertEquals("example insurance berhad", stored.normalizedName)
        assertEquals(3, stored.mentions)
        assertEquals(Confidence.HIGH, stored.confidence)
    }
}
