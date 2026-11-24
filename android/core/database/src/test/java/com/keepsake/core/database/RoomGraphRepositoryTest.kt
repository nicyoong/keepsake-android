package com.keepsake.core.database

import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphRelationshipType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomGraphRepositoryTest {
    private val db = searchDatabase()
    private val repository = RoomGraphRepository(
        relationships = db.graphRelationshipDao(),
        entities = db.entityDao(),
        documents = db.documentDao(),
        events = db.eventDao(),
        aliases = db.entityAliasDao(),
        merges = db.entityMergeDao(),
        links = db.documentEntityDao(),
    )

    @After
    fun tearDown() = db.close()

    @Test
    fun `nodes resolve by record type and hide tombstones`() = runTest {
        seed()

        assertEquals("Invoice", repository.node(GraphNodeIds.document("d1"))!!.displayName)
        assertEquals("Acme", repository.node("ent_org")!!.displayName)
        assertEquals("Coverage ends", repository.node(GraphNodeIds.event("e1"))!!.displayName)
        assertNull(repository.node("missing"))
        assertNull(repository.node(GraphNodeIds.document("gone")))
        assertEquals(listOf("Acme GmbH"), repository.node("ent_org")!!.aliases)
    }

    @Test
    fun `relationships respect direction, type and rejection`() = runTest {
        seed()

        val all = repository.relationships("ent_org")
        val outgoing = repository.relationships(
            "ent_org",
            com.keepsake.domain.graph.GraphDirection.OUTGOING,
        )
        val filtered = repository.relationships(
            "ent_org",
            types = setOf(GraphRelationshipType.REFERENCES),
        )

        assertEquals(3, all.size)
        assertEquals(listOf("r3"), outgoing.map { it.id })
        assertEquals(listOf("r2"), filtered.map { it.id })
        assertEquals(3, repository.observeRelationships("ent_org").first().size)
    }

    @Test
    fun `a profile lists its neighbours, documents, events and aliases`() = runTest {
        seed()

        val profile = repository.profile("ent_org")!!

        assertEquals("Acme", profile.node.displayName)
        assertEquals(setOf("document:d1", "document:d2", "ent_loc"), profile.relatedNodes.map { it.id }.toSet())
        assertEquals(setOf("d1", "d2"), profile.documents.map { it.id }.toSet())
        assertEquals(listOf("e1"), profile.events.map { it.id })
        assertEquals(listOf("Acme GmbH"), profile.aliases.map { it.alias })
        assertTrue(profile.outgoing.any { it.type == GraphRelationshipType.LOCATED_AT })
    }

    @Test
    fun `a slice is bounded and can hide node types`() = runTest {
        seed()

        val slice = repository.slice(
            GraphNodeIds.document("d1"),
            com.keepsake.domain.graph.GraphLimits(
                maxDepth = 2,
                maxNodes = 10,
                maxEdges = 10,
            ),
        )!!
        val filtered = repository.slice(
            GraphNodeIds.document("d1"),
            com.keepsake.domain.graph.GraphLimits(
                maxDepth = 2,
                maxNodes = 10,
                maxEdges = 10,
            ),
            com.keepsake.domain.graph.GraphFilter(
                nodeTypes = setOf(com.keepsake.domain.graph.GraphNodeType.ORGANIZATION),
            ),
        )!!

        assertEquals(setOf("document:d1", "ent_org", "document:d2", "ent_loc"), slice.nodeIds)
        assertEquals(setOf("ent_org"), filtered.nodeIds)
        assertTrue(filtered.relationships.isEmpty())
    }

    @Test
    fun `related documents are explainable and bounded`() = runTest {
        seed()

        val related = repository.relatedDocuments(GraphNodeIds.document("d1"))

        assertEquals(listOf("d2"), related.map { it.documentId })
        assertEquals(2, related.single().depth)
        assertEquals("ISSUED_BY > REFERENCES", related.single().pathLabel)
    }

    @Test
    fun `merge suggestions come only from an alias or an exact name`() = runTest {
        seed()

        assertEquals(listOf("Acme GmbH"), db.entityAliasDao().byEntity("ent_org").map { it.alias })
        assertEquals(2, db.entityDao().byTypes(listOf("ORG")).size)
        assertEquals("ORGANIZATION", repository.node("ent_org")!!.type.name)
        val suggestions = repository.mergeSuggestions("ent_org")

        assertEquals(listOf("ent_dup"), suggestions.map { it.target.id })
        assertEquals("LIKELY_DUPLICATE", suggestions.single().assessment.level.name)
        assertTrue(repository.mergeSuggestions(GraphNodeIds.document("d1")).isEmpty())
    }

    @Test
    fun `the integrity report finds an edge with a missing endpoint`() = runTest {
        seed()
        db.graphRelationshipDao().upsert(
            RelationshipEntity(
                id = "r4",
                sourceNodeId = "ent_org",
                sourceNodeType = "ORGANIZATION",
                targetNodeId = "ent_ghost",
                targetNodeType = "PERSON",
                relationType = "RELATED_TO",
                confidence = 0.4f,
                verificationStatus = "MACHINE",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )

        val report = repository.integrityReport()

        assertEquals(1, report.missingEndpointEdges)
        assertEquals(5, report.checkedEdges)
        assertTrue(!report.isHealthy)
    }

    private suspend fun seed() {
        db.documentDao().upsert(documentEntity("d1", title = "Invoice"))
        db.documentDao().upsert(documentEntity("d2", title = "Contract"))
        db.entityDao().upsert(entity("ent_org", "ORG", "Acme", "acme", "Acme GmbH"))
        db.entityDao().upsert(entity("ent_loc", "LOCATION", "Berlin", "berlin"))
        db.entityDao().upsert(entity("ent_dup", "ORG", "Acme GmbH", "acme gmbh"))
        db.entityAliasDao().insertIgnoring(
            EntityAliasEntity("a1", "ent_org", "Acme GmbH", "acme gmbh", "DOCUMENT", 1L),
        )
        db.eventDao().upsert(
            EventEntity(
                id = "e1",
                documentId = "d1",
                entityId = "ent_org",
                title = "Coverage ends",
                description = null,
                eventDate = LocalDate.of(2026, 1, 1),
                startAt = null,
                location = null,
                createdAt = 1L,
                updatedAt = 1L,
                deletedAt = null,
                syncStatus = "LOCAL",
                version = 1L,
            ).let { it },
        )
        listOf(
            edge("r1", "document:d1", "DOCUMENT", "ent_org", "ORGANIZATION", "ISSUED_BY", "d1"),
            edge("r2", "document:d2", "DOCUMENT", "ent_org", "ORGANIZATION", "REFERENCES", "d2"),
            edge("r3", "ent_org", "ORGANIZATION", "ent_loc", "LOCATION", "LOCATED_AT", null),
        ).forEach { db.graphRelationshipDao().upsert(it) }
        db.graphRelationshipDao().upsert(
            edge("r5", "ent_org", "ORGANIZATION", "ent_dup", "ORGANIZATION", "RELATED_TO", null)
                .copy(verificationStatus = "REJECTED"),
        )
    }

    private fun edge(
        id: String,
        from: String,
        fromType: String,
        to: String,
        toType: String,
        type: String,
        documentId: String?,
    ) = RelationshipEntity(
        id = id,
        sourceNodeId = from,
        sourceNodeType = fromType,
        targetNodeId = to,
        targetNodeType = toType,
        relationType = type,
        documentId = documentId,
        confidence = 0.8f,
        verificationStatus = "MACHINE",
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun entity(id: String, type: String, name: String, normalized: String, aliases: String = "") =
        EntityRecord(
            id = id,
            entityType = type,
            normalizedName = normalized,
            canonicalName = name,
            aliases = aliases,
            confidence = 0.8f,
            metadata = null,
            createdAt = 1L,
            updatedAt = 1L,
            deletedAt = null,
            syncStatus = "LOCAL",
            version = 1L,
        )

}
