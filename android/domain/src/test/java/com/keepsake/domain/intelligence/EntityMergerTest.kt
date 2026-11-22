package com.keepsake.domain.intelligence

import com.keepsake.core.model.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMergerTest {

    private fun entity(name: String, kind: EntityKind = EntityKind.PERSON) = RecognizedEntity(
        kind = kind,
        surface = name,
        normalizedName = EntityNormalizer.normalize(name),
        confidence = Confidence.HIGH,
    )

    @Test
    fun `the same name from two recognizers is merged with a mention count`() {
        val merged = mergeEntities(listOf(entity("Ada Lovelace"), entity("Ada Lovelace")))
        assertEquals(1, merged.size)
        assertEquals(2, merged.single().mentions)
    }

    @Test
    fun `similar names and different kinds are not merged`() {
        val merged = mergeEntities(
            listOf(
                entity("Example Design"),
                entity("Example Design Studio"),
                entity("Ada Lovelace", EntityKind.PERSON),
                entity("Ada Lovelace", EntityKind.ORG),
            ),
        )
        assertEquals(4, merged.size)
    }
}
