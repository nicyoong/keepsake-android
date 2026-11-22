package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import com.keepsake.core.model.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityRecognizerTest {

    @Test
    fun `a recognizer can be exercised with a fake context`() {
        val recognizer = object : EntityRecognizer {
            override fun recognize(context: ExtractionContext) = listOf(
                RecognizedEntity(EntityKind.PERSON, "Ada", "ada", confidence = Confidence.HIGH),
            )
        }
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, "Ada", 0, 3, null, 1L)),
        )
        val entities = recognizer.recognize(
            ExtractionContext("d1", index, DocumentCategory.LETTER),
        )
        assertEquals(EntityKind.PERSON, entities.single().kind)
    }
}
