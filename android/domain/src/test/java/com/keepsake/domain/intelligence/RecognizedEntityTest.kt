package com.keepsake.domain.intelligence

import com.keepsake.core.model.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Test

class RecognizedEntityTest {

    @Test
    fun `an entity keeps its original surface and normalized name`() {
        val entity = RecognizedEntity(
            kind = EntityKind.PERSON,
            surface = "Ada Lovelace",
            normalizedName = "ada lovelace",
            mentions = 2,
            confidence = Confidence.HIGH,
        )
        assertEquals("Ada Lovelace", entity.surface)
        assertEquals("ada lovelace", entity.normalizedName)
        assertEquals(EntityKind.PERSON, entity.kind)
    }

    @Test
    fun `an issue names the field it concerns`() {
        val issue = ExtractionIssue("dates", IssueSeverity.REVIEW, FieldNames.DUE_DATE, "Ambiguous")
        assertEquals(FieldNames.DUE_DATE, issue.fieldName)
    }
}
