package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import com.keepsake.core.model.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonOrgRecognizerTest {

    private fun recognize(text: String): List<RecognizedEntity> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return PersonOrgRecognizer().recognize(
            ExtractionContext("d1", index, DocumentCategory.INSURANCE),
        )
    }

    @Test
    fun `a person label yields a person`() {
        val person = recognize("Policy Holder: Ada Lovelace").single { it.kind == EntityKind.PERSON }
        assertEquals("Ada Lovelace", person.surface)
        assertEquals("ada lovelace", person.normalizedName)
    }

    @Test
    fun `an organization label and a legal suffix are recognized without duplicates`() {
        val entities = recognize("Provider: Example Insurance Berhad\nNorthwind Supply Sdn Bhd")
        assertEquals(2, entities.count { it.kind == EntityKind.ORG })
        assertEquals(2, entities.distinctBy { it.normalizedName }.size)
        assertTrue(entities.any { it.normalizedName == "example insurance berhad" })
    }

    @Test
    fun `a labelled organization is not reported as a person`() {
        assertTrue(
            recognize("Provider: Example Insurance Berhad").none { it.kind == EntityKind.PERSON },
        )
    }
}
