package com.keepsake.core.database

import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.FieldNames
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphRelationshipPublisherTest {
    private val db = searchDatabase()
    private val publisher = GraphRelationshipPublisher(
        db.graphRelationshipDao(),
        db.entityDao(),
        db.documentEntityDao(),
    )

    @After
    fun tearDown() = db.close()

    @Test
    fun `extraction writes edges, creates missing endpoints and links the document`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        db.documentDao().upsert(documentEntity("d2"))

        publisher.publish(result("d2"), "Lease", 10L)

        val rows = db.graphRelationshipDao().byDocument("d2")
        assertEquals(
            setOf("ISSUED_BY", "ISSUED_TO"),
            rows.map { it.relationType }.toSet(),
        )
        assertTrue(rows.all { it.provenance == "MACHINE" })
        assertTrue(rows.all { it.evidenceQuote == "Acme Corp" || it.evidenceQuote == "Ada" })
        val org = db.entityDao().findByNormalizedName("ORG", "acme corp")
        assertNotNull(org)
        assertEquals(
            listOf("d2"),
            db.documentEntityDao().documentIds(org!!.id),
        )
    }

    @Test
    fun `reprocessing replaces machine edges but keeps a user decision`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        publisher.publish(result("d1"), "Lease", 10L)
        val machine = db.graphRelationshipDao().byDocument("d1")
            .first { it.relationType == GraphRelationshipType.ISSUED_BY.name }
        db.graphRelationshipDao().setVerification(machine.id, "CONFIRMED", 11L)

        publisher.publish(result("d1").copy(extractionVersion = 2), "Lease", 12L)

        val rows = db.graphRelationshipDao().byDocument("d1")
        assertEquals(2, rows.size)
        val kept = rows.first { it.relationType == GraphRelationshipType.ISSUED_BY.name }
        assertEquals(machine.id, kept.id)
        assertEquals("CONFIRMED", kept.verificationStatus)
    }

    @Test
    fun `a field without evidence writes nothing`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))

        publisher.publish(
            result("d1").copy(fields = listOf(field(FieldNames.ISSUER, "Acme", evidence = null))),
            "Lease",
            10L,
        )

        assertEquals(0, db.graphRelationshipDao().count())
    }

    private fun result(documentId: String) = DocumentIntelligence(
        documentId = documentId,
        category = DocumentCategory.INVOICE,
        categoryConfidence = Confidence.HIGH,
        categoryMethod = ExtractionMethod.RULE,
        fields = listOf(
            field(FieldNames.ISSUER, "Acme Corp"),
            field(FieldNames.RECIPIENT, "Ada"),
        ),
        extractorVersion = "intelligence-1",
        extractionVersion = 1,
        updatedAt = 10L,
    )

    private fun field(
        name: String,
        value: String,
        evidence: Evidence? = Evidence(1, "d1:c1", 0, value.length, value),
    ): ExtractedField = ExtractedField(
        id = "d1:f:$name:1",
        documentId = "d1",
        name = name,
        label = name,
        sequence = 1,
        value = value,
        normalizedValue = value.lowercase(),
        confidence = Confidence.HIGH,
        method = ExtractionMethod.RULE,
        evidence = evidence,
    )

}
