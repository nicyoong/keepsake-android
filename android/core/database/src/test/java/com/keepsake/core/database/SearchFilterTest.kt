package com.keepsake.core.database

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.search.ParsedSearchQuery
import com.keepsake.domain.search.SearchCategory
import com.keepsake.domain.search.SearchFilter
import com.keepsake.domain.search.SearchQueryParser
import com.keepsake.domain.search.SearchRequest
import com.keepsake.domain.search.SearchResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SearchFilterTest {
    private val db = searchDatabase()
    private val index = db.searchIndexDao()
    private val writer = SearchIndexWriter(
        db, index, db.documentDao(), db.chunkDao(), db.extractedFieldDao(), db.eventDao(),
    )
    private val repository = RoomSearchRepository(index, writer)

    @After
    fun tearDown() = db.close()

    @Test
    fun `document type and state filter together`() = runTest {
        seed()

        assertEquals(listOf("d1"), ids(SearchFilter(types = setOf(DocType.PDF))))
        assertEquals(listOf("d2"), ids(SearchFilter(states = setOf(IngestState.FAILED))))
        assertEquals(listOf("d1"), ids(SearchFilter(types = setOf(DocType.PDF), states = setOf(IngestState.READY))))
        assertTrue(ids(SearchFilter(types = setOf(DocType.IMG), states = setOf(IngestState.READY))).isEmpty())
    }

    @Test
    fun `a date range includes its boundaries`() = runTest {
        seed()

        assertEquals(listOf("d1"), ids(SearchFilter(createdFrom = 1_000L, createdTo = 1_000L)))
        assertEquals(listOf("d1", "d2"), ids(SearchFilter(createdFrom = 1_000L, createdTo = 2_000L)))
    }

    @Test
    fun `a tag filter matches only tagged documents`() = runTest {
        seed()
        db.tagDao().insert(TagEntity("t1", "Finance", "finance", 1L, 1L, null, "LOCAL", 1L))
        db.tagDao().link(DocumentTagCrossRef("d2", "t1", 1L))

        assertEquals(listOf("d2"), ids(SearchFilter(tagId = "t1")))
    }

    @Test
    fun `a person filter matches a linked entity of that kind`() = runTest {
        seed()
        db.entityDao().upsert(entity("p1", "PERSON", "Jane Doe"))
        db.entityDao().upsert(entity("o1", "ORG", "Globex"))
        db.documentEntityDao().upsert(DocumentEntityRelation("d1", "p1", 1, 1f, 1L))
        db.documentEntityDao().upsert(DocumentEntityRelation("d2", "o1", 1, 1f, 1L))

        assertEquals(listOf("d1"), ids(SearchFilter(personEntityId = "p1")))
        assertEquals(listOf("d2"), ids(SearchFilter(organizationEntityId = "o1")))
        assertTrue(ids(SearchFilter(personEntityId = "o1")).isEmpty())
    }

    @Test
    fun `a graph entity and relationship filter select connected documents`() = runTest {
        seed()
        db.entityDao().upsert(entity("o1", "ORG", "Globex"))
        db.documentEntityDao().upsert(DocumentEntityRelation("d1", "o1", 1, 1f, 1L))
        db.graphRelationshipDao().upsert(
            RelationshipEntity(
                id = "r1",
                sourceNodeId = "document:d1",
                sourceNodeType = "DOCUMENT",
                targetNodeId = "o1",
                targetNodeType = "ORGANIZATION",
                relationType = "ISSUED_BY",
                documentId = "d1",
                confidence = 0.9f,
                verificationStatus = "MACHINE",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )

        assertEquals(listOf("d1"), ids(SearchFilter(entityId = "o1")))
        assertEquals(
            listOf("d1"),
            ids(SearchFilter(relationshipType = GraphRelationshipType.ISSUED_BY)),
        )
        assertTrue(ids(SearchFilter(relationshipType = GraphRelationshipType.OWNED_BY)).isEmpty())
    }

    @Test
    fun `a content category filter selects the matching part`() = runTest {
        seed()

        assertEquals(listOf("d1"), ids(SearchFilter(categories = setOf(SearchCategory.TITLE))))
        assertEquals(listOf("d1", "d2"), ids(SearchFilter(categories = setOf(SearchCategory.TEXT))))
    }

    @Test
    fun `filters combine with a full text query`() = runTest {
        seed()

        val results = search("acme", SearchFilter(types = setOf(DocType.PDF), tagId = "t1"))

        assertEquals(emptyList<String>(), results.map { it.documentId })
    }

    @Test
    fun `filter options list tags and recognized entities`() = runTest {
        db.tagDao().insert(TagEntity("t1", "Finance", "finance", 1L, 1L, null, "LOCAL", 1L))
        db.entityDao().upsert(entity("p1", "PERSON", "Jane Doe"))
        db.entityDao().upsert(entity("o1", "ORG", "Globex"))

        val options = repository.filterOptions()

        assertEquals(listOf("Finance"), options.tags.map { it.label })
        assertEquals(listOf("Jane Doe"), options.people.map { it.label })
        assertEquals(listOf("Globex"), options.organizations.map { it.label })
    }

    private suspend fun seed() {
        db.documentDao().upsert(
            documentEntity("d1", title = "Acme lease", createdAt = 1_000L)
                .copy(type = "PDF", state = "READY", name = "lease.pdf"),
        )
        db.documentDao().upsert(
            documentEntity("d2", title = "Invoice", createdAt = 2_000L)
                .copy(type = "IMG", state = "FAILED", name = "invoice.png"),
        )
        db.chunkDao().upsert(textChunk("d1", "d1-c1", 1, text = "Acme supplies paper."))
        db.chunkDao().upsert(textChunk("d2", "d2-c1", 1, text = "Acme photo of a receipt."))
        writer.index("d1")
        writer.index("d2")
    }

    private suspend fun ids(filter: SearchFilter): List<String> =
        search("acme", filter).map { it.documentId }

    private suspend fun search(query: String, filter: SearchFilter): List<SearchResult> {
        val parsed = SearchQueryParser.parse(query) as ParsedSearchQuery.Valid
        return repository.search(SearchRequest(parsed, filter)).results
    }
}
