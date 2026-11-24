package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphRelationshipDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val relationships get() = db.graphRelationshipDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `an edge keeps both endpoints, its type and its evidence`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        relationships.upsert(edge("r1", "document:d1", "ent_org", "ISSUED_BY"))

        val stored = relationships.byId("r1")!!

        assertEquals("document:d1", stored.sourceNodeId)
        assertEquals("DOCUMENT", stored.sourceNodeType)
        assertEquals("ent_org", stored.targetNodeId)
        assertEquals("ISSUED_BY", stored.relationType)
        assertEquals("Issuer", stored.description)
        assertEquals(2, stored.evidencePage)
        assertEquals(listOf("r1"), relationships.around("ent_org", 10).map { it.id })
        assertEquals(listOf("r1"), relationships.outgoing("document:d1", 10).map { it.id })
        assertEquals(listOf("r1"), relationships.incoming("ent_org", 10).map { it.id })
        assertEquals(listOf("r1"), relationships.aroundMany(setOf("document:d1"), 10).map { it.id })
        assertEquals(listOf("r1"), relationships.observeAround("ent_org", 10).first().map { it.id })
    }

    @Test
    fun `the same triple is refused and a machine insert never replaces a user edge`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        relationships.insertIgnoring(edge("r1", "document:d1", "ent_org", "ISSUED_BY", user = true))
        relationships.insertIgnoring(edge("r2", "document:d1", "ent_org", "ISSUED_BY"))

        val stored = relationships.byId("r1")!!
        assertEquals(1, relationships.count())
        assertEquals("USER", stored.provenance)
        assertNull(relationships.byId("r2"))
    }

    @Test
    fun `a verification decision is recorded without losing the edge`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        relationships.upsert(edge("r1", "document:d1", "ent_org", "ISSUED_BY"))

        relationships.setVerification("r1", "CONFIRMED", 5L)
        relationships.setType("r1", "REFERENCES", "EDITED", 6L)

        val stored = relationships.byId("r1")!!
        assertEquals("EDITED", stored.verificationStatus)
        assertEquals("REFERENCES", stored.relationType)
        assertEquals("USER", stored.provenance)
        assertEquals(3L, stored.version)
    }

    @Test
    fun `deleting the source document cascades to the edge`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        relationships.upsert(edge("r1", "document:d1", "ent_org", "ISSUED_BY"))

        db.documentDao().delete("d1")

        assertEquals(0, relationships.count())
        assertTrue(relationships.byDocument("d1").isEmpty())
    }

    @Test
    fun `deleting around a node removes only its edges`() = runTest {
        db.documentDao().upsert(documentEntity("d1"))
        relationships.upsert(edge("r1", "document:d1", "ent_org", "ISSUED_BY"))
        relationships.upsert(edge("r2", "ent_org", "document:d1", "LOCATED_AT"))

        relationships.deleteAround("ent_org")

        assertEquals(0, relationships.count())
        assertTrue(relationships.duplicateKeys().isEmpty())
    }

    private fun edge(
        id: String,
        from: String,
        to: String,
        type: String,
        user: Boolean = false,
    ) = RelationshipEntity(
        id = id,
        sourceNodeId = from,
        sourceNodeType = "DOCUMENT",
        targetNodeId = to,
        targetNodeType = "ORGANIZATION",
        relationType = type,
        description = "Issuer",
        documentId = "d1",
        evidencePage = 2,
        evidenceChunkId = "d1:c1",
        evidenceStart = 0,
        evidenceEnd = 4,
        evidenceQuote = "Acme",
        confidence = 0.9f,
        verificationStatus = if (user) "CONFIRMED" else "MACHINE",
        extractionMethod = if (user) "USER" else "RULE",
        provenance = if (user) "USER" else "MACHINE",
        createdAt = 1L,
        updatedAt = 1L,
    )
}
