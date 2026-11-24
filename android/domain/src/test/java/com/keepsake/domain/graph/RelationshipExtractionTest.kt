package com.keepsake.domain.graph

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.EventType
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.FieldNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class RelationshipExtractionTest {

    private val acme = RecognizedEntityRef("ent_acme", GraphNodeType.ORGANIZATION, "Acme Corp", "acme corp")
    private val ada = RecognizedEntityRef("ent_ada", GraphNodeType.PERSON, "Ada Lovelace", "ada lovelace")
    private val laptop = RecognizedEntityRef("ent_laptop", GraphNodeType.ASSET, "Laptop", "laptop")

    @Test
    fun `an invoice states who issued it and who it was issued to`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.INVOICE,
                fields = listOf(
                    field(FieldNames.ISSUER, "Acme Corp"),
                    field(FieldNames.RECIPIENT, "Ada Lovelace"),
                ),
                entities = listOf(acme, ada),
            ),
        )

        val issuer = candidates.first { it.type == GraphRelationshipType.ISSUED_BY }
        assertEquals("document:d1", issuer.sourceNodeId)
        assertEquals("ent_acme", issuer.targetNodeId)
        assertEquals(GraphNodeType.ORGANIZATION, issuer.targetNodeType)
        assertEquals("Acme Corp", issuer.evidence.quote)
        assertEquals(
            "ent_ada",
            candidates.first { it.type == GraphRelationshipType.ISSUED_TO }.targetNodeId,
        )
    }

    @Test
    fun `a receipt is purchased from the merchant`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.RECEIPT,
                fields = listOf(field(FieldNames.MERCHANT, "Acme Corp")),
                entities = listOf(acme),
            ),
        )

        assertEquals(GraphRelationshipType.PURCHASED_FROM, candidates.single().type)
        assertEquals("ent_acme", candidates.single().targetNodeId)
    }

    @Test
    fun `a contract references its counterparty`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.CONTRACT,
                fields = listOf(field(FieldNames.PARTY, "Acme Corp")),
                entities = listOf(acme),
            ),
        )

        assertEquals(GraphRelationshipType.REFERENCES, candidates.single().type)
    }

    @Test
    fun `an asset is owned by the stated owner`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.INSURANCE,
                fields = listOf(
                    field(FieldNames.ASSET_NAME, "Laptop"),
                    field(FieldNames.ASSET_OWNER, "Ada Lovelace"),
                ),
                entities = listOf(ada, laptop),
            ),
        )

        val ownership = candidates.first { it.type == GraphRelationshipType.OWNED_BY }
        assertEquals("ent_laptop", ownership.sourceNodeId)
        assertEquals("ent_ada", ownership.targetNodeId)
    }

    @Test
    fun `a policy covers a stated asset`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.INSURANCE,
                fields = listOf(field(FieldNames.COVERED_ASSET, "Laptop")),
                entities = listOf(laptop),
            ),
        )

        val coverage = candidates.single()
        assertEquals(GraphRelationshipType.COVERED_BY, coverage.type)
        assertEquals("ent_laptop", coverage.sourceNodeId)
        assertEquals("document:d1", coverage.targetNodeId)
    }

    @Test
    fun `an extracted event is associated with its source document`() {
        val event = ExtractedEvent(
            id = "e1",
            type = EventType.COVERAGE_END,
            date = null,
            title = "Coverage ends",
            confidence = Confidence.HIGH,
            evidence = evidence("Coverage ends 2026-01-01"),
        )

        val candidates = DeterministicRelationshipExtractor.extract(
            context(DocumentCategory.INSURANCE, events = listOf(event)),
        )

        assertEquals(GraphRelationshipType.ASSOCIATED_WITH, candidates.single().type)
        assertEquals("event:e1", candidates.single().sourceNodeId)
        assertEquals("document:d1", candidates.single().targetNodeId)
    }

    @Test
    fun `a field without evidence produces no relationship`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.INVOICE,
                fields = listOf(field(FieldNames.ISSUER, "Acme Corp", evidence = null)),
                entities = listOf(acme),
            ),
        )

        assertTrue(candidates.isEmpty())
    }

    @Test
    fun `an event without evidence produces no relationship`() {
        val event = ExtractedEvent(
            id = "e1",
            type = EventType.PAYMENT_DUE,
            date = null,
            title = "Due",
            confidence = Confidence.MEDIUM,
        )

        assertTrue(
            DeterministicRelationshipExtractor.extract(
                context(DocumentCategory.INVOICE, events = listOf(event)),
            ).isEmpty(),
        )
    }

    @Test
    fun `conflicting values stay as two evidenced candidates`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.INVOICE,
                fields = listOf(
                    field(FieldNames.ISSUER, "Acme Corp", sequence = 1),
                    field(FieldNames.ISSUER, "Other Ltd", sequence = 2, quote = "Other Ltd"),
                ),
                entities = listOf(acme),
            ),
        )

        assertEquals(2, candidates.count { it.type == GraphRelationshipType.ISSUED_BY })
        assertEquals(
            setOf("Acme Corp", "Other Ltd"),
            candidates.map { it.targetName }.toSet(),
        )
    }

    @Test
    fun `a repeated identical field is emitted once`() {
        val candidates = DeterministicRelationshipExtractor.extract(
            context(
                DocumentCategory.RECEIPT,
                fields = listOf(
                    field(FieldNames.MERCHANT, "Acme Corp", sequence = 1),
                    field(FieldNames.MERCHANT, "Acme Corp", sequence = 2),
                ),
                entities = listOf(acme),
            ),
        )

        assertEquals(1, candidates.size)
    }

    private fun context(
        category: DocumentCategory,
        fields: List<ExtractedField> = emptyList(),
        entities: List<RecognizedEntityRef> = emptyList(),
        events: List<ExtractedEvent> = emptyList(),
    ) = RelationshipExtractionContext(
        documentId = "d1",
        documentTitle = "Lease",
        category = category,
        fields = fields,
        events = events,
        entities = entities,
    )

    private fun field(
        name: String,
        value: String,
        sequence: Int = 1,
        quote: String = value,
        evidence: Evidence? = evidence(quote),
    ) = ExtractedField(
        id = "d1:f:$name:$sequence",
        documentId = "d1",
        name = name,
        label = name,
        sequence = sequence,
        value = value,
        normalizedValue = value.lowercase(),
        confidence = Confidence.HIGH,
        method = ExtractionMethod.RULE,
        evidence = evidence,
    )

    private fun evidence(quote: String) = Evidence(
        pageNumber = 1,
        chunkId = "d1:c1",
        start = 0,
        end = quote.length,
        quote = quote,
    )
}
