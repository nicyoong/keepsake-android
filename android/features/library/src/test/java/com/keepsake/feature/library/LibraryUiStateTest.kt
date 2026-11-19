package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibraryFilter
import com.keepsake.domain.library.LibraryQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryUiStateTest {

    @Test
    fun `a loading state is not empty`() {
        val state = LibraryUiState()

        assertTrue(state.isLoading)
        assertFalse(state.isEmpty)
        assertEquals(LibraryEmptyReason.NONE, state.emptyReason)
    }

    @Test
    fun `empty reasons distinguish no documents, no matches and empty categories`() {
        assertEquals(LibraryEmptyReason.NO_DOCUMENTS, emptyState().emptyReason)
        assertEquals(
            LibraryEmptyReason.EMPTY_CATEGORY,
            emptyState(LibraryQuery(filter = LibraryFilter(type = DocType.PDF))).emptyReason,
        )
        assertEquals(
            LibraryEmptyReason.NO_MATCHES,
            emptyState(LibraryQuery(search = "lease")).emptyReason,
        )
        assertEquals(
            LibraryEmptyReason.NO_MATCHES,
            emptyState(
                LibraryQuery(
                    filter = LibraryFilter(type = DocType.PDF, state = IngestState.READY),
                ),
            ).emptyReason,
        )
    }

    @Test
    fun `content knows selection and further pages`() {
        val document = Document(
            id = "d1",
            contentHash = "",
            name = "d1.pdf",
            type = DocType.PDF,
            createdAt = 1L,
        )
        val state = LibraryUiState(
            documents = listOf(document),
            totalCount = 3,
            isLoading = false,
            selectedIds = setOf("d1"),
        )

        assertFalse(state.isEmpty)
        assertTrue(state.isSelectionMode)
        assertTrue(state.hasFilters.not())
        assertTrue(state.canLoadMore)
    }

    private fun emptyState(query: LibraryQuery = LibraryQuery()) =
        LibraryUiState(query = query, isLoading = false)
}
