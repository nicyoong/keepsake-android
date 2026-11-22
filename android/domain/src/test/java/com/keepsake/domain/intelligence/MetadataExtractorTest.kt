package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

class MetadataExtractorTest {

    @Test
    fun `an extractor can run independently with a fake context`() {
        val extractor = object : MetadataExtractor {
            override val category: DocumentCategory? = null
            override fun extract(context: ExtractionContext): List<ExtractedField> =
                listOf(context.field(FieldNames.TITLE, "Note", Confidence.LOW))
        }
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, "Note", 0, 4, null, 1L)),
        )
        val fields = extractor.extract(ExtractionContext("d1", index, DocumentCategory.LETTER))
        assertEquals(FieldNames.TITLE, fields.single().name)
    }
}
