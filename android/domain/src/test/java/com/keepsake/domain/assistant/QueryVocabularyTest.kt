package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueryVocabularyTest {
    @Test
    fun `category and field words map to the extraction vocabulary`() {
        assertEquals(setOf(DocumentCategory.INVOICE), QueryVocabulary.categories("find latest vehicle invoice"))
        assertEquals(setOf(DocumentCategory.CONTRACT), QueryVocabulary.categories("which contracts expire soon"))
        assertEquals(setOf("expiration_date", "coverage_end"), QueryVocabulary.fields("when does my insurance expire"))
        assertEquals(setOf("premium"), QueryVocabulary.fields("how much is the premium"))
    }

    @Test
    fun `search text drops question and filter words`() {
        assertEquals("vehicle", QueryVocabulary.searchText("find my latest vehicle invoice"))
        assertEquals("maintenance", QueryVocabulary.searchText("how much did i spend on maintenance last year"))
        assertNull(QueryVocabulary.searchText("show my documents"))
    }
}
