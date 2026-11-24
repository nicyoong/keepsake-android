package com.keepsake.core.database

import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.RelationshipDraft
import com.keepsake.domain.intelligence.ReviewStatus
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomGraphEditorTest {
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
    private val editor = RoomGraphEditor(
        db = db,
        reader = repository,
        relationships = db.graphRelationshipDao(),
        audit = db.graphAuditDao(),
        entities = db.entityDao(),
        aliases = db.entityAliasDao(),
        merges = db.entityMergeDao(),
        links = db.documentEntityDao(),
    )

    @Before
    fun seed() = kotlinx.coroutines.runBlocking {
        db.documentDao().upsert(documentEntity("d1"))
        db.entityDao().upsert(entity("ent_org", "ORG", "Acme", "acme"))
        db.entityDao().upsert(entity("ent_person", "PERSON", "Ada Lovelace", "ada lovelace"))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a user relationship is evidence free, confirmed and audited`() = runTest {
        val id = editor.createRelationship(
            RelationshipDraft(
                sourceNodeId = GraphNodeIds.document("d1"),
                targetNodeId = "ent_org",
                type = GraphRelationshipType.ISSUED_BY,
                description = "I checked this",
                documentId = "d1",
            ),
            at = 10L,
        )!!

        val row = db.graphRelationshipDao().byId(id)!!
        assertEquals("USER", row.provenance)
        assertEquals("CONFIRMED", row.verificationStatus)
        assertEquals("I checked this", row.description)
        assertNotNull(db.graphAuditDao().recent().firstOrNull { it.entityId == id })
    }

    @Test
    fun `a repeated user relationship updates the stored edge instead of duplicating it`() = runTest {
        val draft = RelationshipDraft(
            GraphNodeIds.document("d1"),
            "ent_org",
            GraphRelationshipType.ISSUED_BY,
        )

        val first = editor.createRelationship(draft, 10L)
        val second = editor.createRelationship(draft.copy(description = "Checked again"), 11L)!!

        assertEquals(first, second)
        assertEquals(1, db.graphRelationshipDao().count())
        assertEquals("Checked again", db.graphRelationshipDao().byId(second)!!.description)
    }

    @Test
    fun `a user edge is never replaced by a later machine write`() = runTest {
        val id = editor.createRelationship(
            RelationshipDraft(GraphNodeIds.document("d1"), "ent_org", GraphRelationshipType.ISSUED_BY),
            10L,
        )!!
        val machine = RelationshipEntity(
            id = "r_machine",
            sourceNodeId = "document:d1",
            sourceNodeType = "DOCUMENT",
            targetNodeId = "ent_org",
            targetNodeType = "ORGANIZATION",
            relationType = "ISSUED_BY",
            confidence = 0.4f,
            verificationStatus = "MACHINE",
            createdAt = 12L,
            updatedAt = 12L,
        )

        db.graphRelationshipDao().insertIgnoring(machine)

        assertEquals("USER", db.graphRelationshipDao().byId(id)!!.provenance)
        assertNull(db.graphRelationshipDao().byId("r_machine"))
    }

    @Test
    fun `confirm, retype and reject update provenance and audit trail`() = runTest {
        val id = editor.createRelationship(
            RelationshipDraft(GraphNodeIds.document("d1"), "ent_org", GraphRelationshipType.ISSUED_BY),
            10L,
        )!!

        assertTrue(editor.updateRelationshipType(id, GraphRelationshipType.ISSUED_TO, 11L))
        assertTrue(editor.rejectRelationship(id, 12L))
        assertTrue(editor.confirmRelationship(id, 13L))

        val row = db.graphRelationshipDao().byId(id)!!
        assertEquals("ISSUED_TO", row.relationType)
        assertEquals("CONFIRMED", row.verificationStatus)
        assertEquals(ReviewStatus.CONFIRMED.name, row.verificationStatus)
        assertEquals(4, db.graphAuditDao().recent().count { it.entityId == id })
    }

    @Test
    fun `deleting an edge removes it and records the action`() = runTest {
        val id = editor.createRelationship(
            RelationshipDraft(GraphNodeIds.document("d1"), "ent_org", GraphRelationshipType.ISSUED_BY),
            10L,
        )!!

        assertTrue(editor.deleteRelationship(id, 11L))

        assertNull(db.graphRelationshipDao().byId(id))
        assertTrue(db.graphAuditDao().recent().any { it.action == "RELATIONSHIP_DELETED" })
    }

    @Test
    fun `a merge moves edges, keeps the alias and can be undone`() = runTest {
        db.entityDao().upsert(entity("ent_dup", "PERSON", "Ada L", "ada l"))
        db.graphRelationshipDao().upsert(edge("r1", "document:d1", "ent_person", "ISSUED_TO"))
        db.graphRelationshipDao().upsert(edge("r2", "ent_person", "ent_dup", "RELATED_TO"))

        val mergeId = editor.mergeEntities("ent_person", "ent_dup", 20L)!!

        assertEquals("ent_dup", db.graphRelationshipDao().byId("r1")!!.targetNodeId)
        assertNull(db.graphRelationshipDao().byId("r2"))
        assertNull(repository.node("ent_person"))
        assertEquals("Ada Lovelace", db.entityAliasDao().byEntity("ent_dup").single().alias)
        assertEquals(
            listOf("ent_person"),
            repository.profile("ent_dup")!!.mergedFrom.map { it.sourceEntityId },
        )

        assertTrue(editor.undoMerge(mergeId, 21L))

        assertEquals("ent_person", db.graphRelationshipDao().byId("r1")!!.targetNodeId)
        assertNotNull(db.graphRelationshipDao().byId("r2"))
        assertNotNull(repository.node("ent_person"))
        assertEquals("UNDONE", db.entityMergeDao().byId(mergeId)!!.status)
    }

    @Test
    fun `a merge refuses nodes of different types`() = runTest {
        assertNull(editor.mergeEntities("ent_person", "ent_org", 20L))
    }

    @Test
    fun `deleting a document removes its stated and referenced edges`() = runTest {
        db.graphRelationshipDao().upsert(edge("r1", "document:d1", "ent_org", "ISSUED_BY"))
        db.graphRelationshipDao().upsert(edge("r2", "ent_org", "document:d1", "REFERENCES"))

        val removed = editor.deleteDocumentRelationships("d1")

        assertEquals(2, removed)
        assertEquals(0, db.graphRelationshipDao().count())
    }

    private fun edge(id: String, from: String, to: String, type: String) = RelationshipEntity(
        id = id,
        sourceNodeId = from,
        sourceNodeType = if (GraphNodeIds.isDocument(from)) "DOCUMENT" else "PERSON",
        targetNodeId = to,
        targetNodeType = if (GraphNodeIds.isDocument(to)) "DOCUMENT" else "PERSON",
        relationType = type,
        documentId = "d1",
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
        aliases = "",
        confidence = 0.8f,
        metadata = null,
        createdAt = 1L,
        updatedAt = 1L,
        deletedAt = null,
        syncStatus = "LOCAL",
        version = 1L,
    )
}
