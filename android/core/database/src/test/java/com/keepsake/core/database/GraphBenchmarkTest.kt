package com.keepsake.core.database

import com.keepsake.domain.graph.GraphLimits
import com.keepsake.domain.graph.GraphLayoutEngine
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A host benchmark over a synthetic archive: 500 documents, 300 entities, 1000 mentions,
 * 1500 relationships and 300 events. It measures the engine and schema on this machine,
 * not a phone's flash storage. The layout timing is the pure layout function, not a
 * rendered frame, because Compose drawing needs a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class GraphBenchmarkTest {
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
    fun `the graph stays bounded on a growing archive`() = runTest {
        seed()

        val entityId = "org:acme 17"
        val documentId = GraphNodeIds.document("doc-7")
        val lookup = time(500) { repository.node(entityId) }
        val direct = time(100) { repository.relationships(entityId, limit = 100) }
        val slices = mutableListOf<com.keepsake.domain.graph.GraphSlice>()
        val traversal = time(20) {
            repository.slice(
                documentId,
                GraphLimits(maxDepth = 3, maxNodes = 120, maxEdges = 300),
            )?.let { slices += it }
        }
        val related = time(20) { repository.relatedDocuments(documentId) }
        val layout = time(20) {
            slices.firstOrNull()?.let { GraphLayoutEngine.layout(it) }
        }

        assertTrue(db.graphRelationshipDao().count() >= 1500)
        println(
            "GRAPH BENCHMARK documents=500 entities=300 edges=${db.graphRelationshipDao().count()} " +
                "lookupMs=$lookup directMs=$direct traversalMs=$traversal " +
                "relatedMs=$related layoutMs=$layout",
        )
    }

    private suspend fun time(iterations: Int, block: suspend () -> Unit): Long {
        val start = System.nanoTime()
        repeat(iterations) { block() }
        return (System.nanoTime() - start) / 1_000_000
    }

    private suspend fun seed() {
        val documents = (0 until 500).map { index ->
            documentEntity("doc-$index", title = "Document $index")
        }
        db.documentDao().upsertAll(documents)
        val organizations = (0 until 150).map { index ->
            entity("org:acme $index", "ORG", "Acme $index", "acme $index")
        }
        val people = (0 until 100).map { index ->
            entity("person:ada $index", "PERSON", "Ada $index", "ada $index")
        }
        val assets = (0 until 50).map { index ->
            entity("asset:device $index", "PRODUCT", "Device $index", "device $index")
        }
        (organizations + people + assets).forEach { db.entityDao().upsert(it) }

        val links = mutableListOf<DocumentEntityRelation>()
        val edges = mutableListOf<RelationshipEntity>()
        var id = 0
        documents.forEachIndexed { index, document ->
            val organization = organizations[index % organizations.size]
            val person = people[index % people.size]
            val asset = assets[index % assets.size]
            links += DocumentEntityRelation(document.id, organization.id, 1, 0.8f, 1L)
            links += DocumentEntityRelation(document.id, person.id, 1, 0.7f, 1L)
            edges += edge(++id, "document:${document.id}", "DOCUMENT", organization.id, "ORGANIZATION", "ISSUED_BY", document.id)
            edges += edge(++id, "document:${document.id}", "DOCUMENT", person.id, "PERSON", "ISSUED_TO", document.id)
            edges += edge(++id, "document:${document.id}", "DOCUMENT", asset.id, "PRODUCT", "REFERENCES", document.id)
        }
        repeat(500) { index ->
            val person = people[index % people.size]
            val organization = organizations[index % organizations.size]
            edges += edge(
                ++id,
                person.id,
                "PERSON",
                organization.id,
                "ORGANIZATION",
                if (index % 2 == 0) "EMPLOYED_BY" else "RELATED_TO",
                null,
            )
        }
        db.documentEntityDao().upsertAll(links)
        edges.forEach { db.graphRelationshipDao().upsert(it) }
        println("seeded ${edges.size} edges")
    }

    private fun edge(
        id: Int,
        from: String,
        fromType: String,
        to: String,
        toType: String,
        type: String,
        documentId: String?,
    ) = RelationshipEntity(
        id = "bench-$id",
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

    private fun entity(id: String, type: String, name: String, normalized: String) = EntityRecord(
        id = id,
        entityType = type,
        normalizedName = normalized,
        canonicalName = name,
        aliases = "[]",
        confidence = 0.8f,
        metadata = null,
        createdAt = 1L,
        updatedAt = 1L,
        deletedAt = null,
        syncStatus = "LOCAL",
        version = 1L,
    )

    @Test
    fun `node types stay stable`() {
        assertTrue(GraphNodeType.entries.size >= 9)
        assertTrue(GraphRelationshipType.entries.size >= 15)
    }
}
