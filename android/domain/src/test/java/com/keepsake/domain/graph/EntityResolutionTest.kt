package com.keepsake.domain.graph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class EntityResolutionTest {

    private fun person(
        id: String,
        name: String,
        aliases: Set<String> = emptySet(),
        identifiers: Set<String> = emptySet(),
        documents: Set<String> = emptySet(),
    ) = EntityIdentity(
        id = id,
        type = GraphNodeType.PERSON,
        name = name,
        normalizedName = EntityIdentity.normalize(name),
        aliases = aliases,
        identifiers = identifiers,
        documentIds = documents,
    )

    @Test
    fun `an exact normalized name is an exact duplicate suggestion`() {
        val result = EntityResolver.assess(person("a", "Ada Lovelace"), person("b", "ada lovelace"))

        assertEquals(ResolutionLevel.EXACT_DUPLICATE, result.level)
        assertTrue(result.suggestsMerge)
    }

    @Test
    fun `a known alias makes a likely duplicate`() {
        val result = EntityResolver.assess(
            person("a", "Ada Lovelace", aliases = setOf("A. Lovelace")),
            person("b", "A. Lovelace"),
        )

        assertEquals(ResolutionLevel.LIKELY_DUPLICATE, result.level)
    }

    @Test
    fun `a shared identifier makes a likely duplicate`() {
        val result = EntityResolver.assess(
            person("a", "Ada", identifiers = setOf("tax:1")),
            person("b", "Augusta", identifiers = setOf("tax:1")),
        )

        assertEquals(ResolutionLevel.LIKELY_DUPLICATE, result.level)
    }

    @Test
    fun `a similar name with a legal suffix is only a possible match`() {
        val org = { id: String, name: String ->
            EntityIdentity(id, GraphNodeType.ORGANIZATION, name, EntityIdentity.normalize(name))
        }
        val result = EntityResolver.assess(org("a", "Acme Corporation"), org("b", "Acme Corp"))

        assertEquals(ResolutionLevel.POSSIBLE_MATCH, result.level)
        assertFalse(result.suggestsMerge)
    }

    @Test
    fun `the same name in different types is unrelated`() {
        val person = person("a", "Acme")
        val org = EntityIdentity(
            id = "b",
            type = GraphNodeType.ORGANIZATION,
            name = "Acme",
            normalizedName = "acme",
        )

        assertEquals(ResolutionLevel.UNRELATED, EntityResolver.assess(person, org).level)
    }

    @Test
    fun `candidates never include a possible match or an unrelated record`() {
        val target = person("a", "Ada Lovelace", aliases = setOf("Countess"))
        val others = listOf(
            person("b", "Ada Lovelace"),
            person("c", "Countess"),
            person("d", "Grace Hopper"),
        )

        val ids = EntityResolver.candidates(target, others).map { it.first.id }

        assertEquals(listOf("b", "c"), ids)
    }

    @Test
    fun `a merge rewires edges, drops the new self loop and keeps one duplicate`() {
        val source = person("ent_a", "Ada Lovelace")
        val target = person("ent_b", "Ada L")
        val org = GraphNodeType.ORGANIZATION
        val document = GraphNodeType.DOCUMENT

        val edges = listOf(
            edge("r1", "document:d1", document, "ent_a", GraphNodeType.PERSON),
            edge("r2", "document:d2", document, "ent_b", GraphNodeType.PERSON, user = true),
            edge("r3", "ent_a", GraphNodeType.PERSON, "ent_b", GraphNodeType.PERSON),
            edge(
                "r4",
                "ent_a",
                GraphNodeType.PERSON,
                "ent_org",
                org,
                confidence = 0.7f,
                type = GraphRelationshipType.EMPLOYED_BY,
            ),
            edge(
                "r5",
                "ent_a",
                GraphNodeType.PERSON,
                "ent_org",
                org,
                confidence = 0.5f,
                user = true,
                type = GraphRelationshipType.EMPLOYED_BY,
            ),
        )

        val plan = MergePlanner.plan(source, target, edges)

        assertEquals(setOf("r1", "r2", "r5"), plan.rewrites.map { it.relationship.id }.toSet())
        assertEquals(setOf("r3", "r4"), plan.droppedIds)
        assertEquals(
            setOf("r1", "r5"),
            plan.rewrites.filter { it.changed }.map { it.relationship.id }.toSet(),
        )
        assertEquals(2, plan.movedEdges)
        assertEquals("ent_b", plan.rewrites.first { it.relationship.id == "r1" }.relationship.targetNodeId)
        assertEquals(
            "ent_a",
            plan.rewrites.first { it.relationship.id == "r1" }.previousTargetNodeId,
        )
        assertEquals(listOf("ada l", "ada lovelace"), plan.aliases)
    }

    @Test
    fun `a merge can be rolled back from the recorded previous endpoints`() {
        val source = person("ent_a", "Ada Lovelace")
        val target = person("ent_b", "Ada L")
        val original = edge("r1", "document:d1", GraphNodeType.DOCUMENT, "ent_a", GraphNodeType.PERSON)

        val plan = MergePlanner.plan(source, target, listOf(original))
        val restored = plan.rewrites.map { rewrite ->
            rewrite.relationship.copy(
                sourceNodeId = rewrite.previousSourceNodeId,
                sourceNodeType = rewrite.previousSourceType,
                targetNodeId = rewrite.previousTargetNodeId,
                targetNodeType = rewrite.previousTargetType,
            )
        }

        assertEquals("ent_b", plan.rewrites.single().relationship.targetNodeId)
        assertEquals(original, restored.single())
    }

    @Test
    fun `a merge refuses different node types`() {
        val result = runCatching {
            MergePlanner.plan(
                person("ent_a", "Ada"),
                EntityIdentity("ent_b", GraphNodeType.ORGANIZATION, "Ada", "ada"),
                emptyList(),
            )
        }

        assertTrue(result.isFailure)
    }

    private fun edge(
        id: String,
        from: String,
        fromType: GraphNodeType,
        to: String,
        toType: GraphNodeType,
        confidence: Float = 0.8f,
        user: Boolean = false,
        type: GraphRelationshipType? = null,
    ) = GraphRelationship(
        id = id,
        sourceNodeId = from,
        sourceNodeType = fromType,
        targetNodeId = to,
        targetNodeType = toType,
        type = type ?: if (fromType == GraphNodeType.DOCUMENT) {
            GraphRelationshipType.ISSUED_TO
        } else {
            GraphRelationshipType.RELATED_TO
        },
        confidence = confidence,
        provenance = if (user) RelationshipProvenance.USER else RelationshipProvenance.MACHINE,
        createdAt = 1L,
        updatedAt = 1L,
    )
}
