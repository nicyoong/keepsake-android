package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentClassifierTest {
    private val classifier = IntentClassifier()

    @Test
    fun `example questions map to supported intents`() {
        assertEquals(AssistantIntent.TIMELINE_QUERY, classifier.classify("when does my insurance expire"))
        assertEquals(AssistantIntent.DOCUMENT_SEARCH, classifier.classify("find my latest vehicle invoice"))
        assertEquals(AssistantIntent.AGGREGATION, classifier.classify("how much did i spend on maintenance last year"))
        assertEquals(AssistantIntent.TIMELINE_QUERY, classifier.classify("which contracts expire soon"))
        assertEquals(AssistantIntent.MULTI_DOCUMENT_REASONING, classifier.classify("show documents related to my previous employer"))
        assertEquals(AssistantIntent.COMPARISON, classifier.classify("compare two insurance policies"))
        assertEquals(AssistantIntent.MULTI_DOCUMENT_REASONING, classifier.classify("find all receipts mentioning a particular product"))
        assertEquals(AssistantIntent.DOCUMENT_SEARCH, classifier.classify("what warranties do i currently have"))
        assertEquals(AssistantIntent.MULTI_DOCUMENT_REASONING, classifier.classify("which documents mention a particular address"))
    }

    @Test
    fun `field lookup and general knowledge stay distinct`() {
        assertEquals(AssistantIntent.FIELD_LOOKUP, classifier.classify("what is my policy number"))
        assertEquals(AssistantIntent.FIELD_LOOKUP, classifier.classify("how much is the premium"))
        assertEquals(AssistantIntent.ENTITY_LOOKUP, classifier.classify("who is acme insurance"))
        assertEquals(AssistantIntent.GENERAL_INFORMATION, classifier.classify("what is a deductible"))
    }
}
