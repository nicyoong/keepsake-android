package com.keepsake.domain.search

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.graph.GraphRelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFilterTest {

    @Test
    fun `an empty filter is inactive`() {
        val filter = SearchFilter()

        assertFalse(filter.isActive)
        assertEquals(0, filter.activeCount)
    }

    @Test
    fun `every populated dimension is counted once`() {
        val filter = SearchFilter(
            types = setOf(DocType.PDF),
            states = setOf(IngestState.READY),
            createdFrom = 1L,
            tagId = "t1",
            personEntityId = "e1",
            categories = setOf(SearchCategory.TEXT),
        )

        assertTrue(filter.isActive)
        assertEquals(6, filter.activeCount)
    }

    @Test
    fun `a graph entity and relationship narrow the filter`() {
        val filter = SearchFilter(entityId = "e1", relationshipType = GraphRelationshipType.ISSUED_BY)

        assertTrue(filter.isActive)
        assertEquals(2, filter.activeCount)
    }

    @Test
    fun `a date window counts as one filter`() {
        assertEquals(1, SearchFilter(createdFrom = 10L, createdTo = 20L).activeCount)
    }
}
