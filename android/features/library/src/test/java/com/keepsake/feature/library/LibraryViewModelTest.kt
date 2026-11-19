package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.usecase.ObserveLibraryCount
import com.keepsake.domain.library.LibrarySort
import com.keepsake.domain.usecase.ObserveLibraryPage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LibraryViewModelTest {
    private val pages = mockk<ObserveLibraryPage>()
    private val counts = mockk<ObserveLibraryCount>()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `publishes the first page of documents`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))
        every { counts(any()) } returns flowOf(1)

        val viewModel = LibraryViewModel(pages, counts)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf("d1"), viewModel.uiState.value.documents.map { it.id })
        assertEquals(1, viewModel.uiState.value.totalCount)
    }

    @Test
    fun `switches view mode and toggles selection`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))
        every { counts(any()) } returns flowOf(1)
        val viewModel = LibraryViewModel(pages, counts)
        advanceUntilIdle()

        viewModel.setViewMode(LibraryViewMode.GRID)
        viewModel.toggleSelection("d1")
        advanceUntilIdle()

        assertEquals(LibraryViewMode.GRID, viewModel.uiState.value.viewMode)
        assertEquals(setOf("d1"), viewModel.uiState.value.selectedIds)
        assertTrue(viewModel.uiState.value.isSelectionMode)

        viewModel.clearSelection()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `applies sort and filters to the database query`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(emptyList())
        every { counts(any()) } returns flowOf(0)
        val viewModel = LibraryViewModel(pages, counts)
        advanceUntilIdle()

        viewModel.setSort(LibrarySort.NAME_ASC)
        viewModel.setType(DocType.PDF)
        viewModel.setStatus(IngestState.READY)
        advanceUntilIdle()

        verify { pages(match { it.sort == LibrarySort.NAME_ASC }, any(), any()) }
        verify {
            pages(
                match {
                    it.filter.type == DocType.PDF && it.filter.state == IngestState.READY
                },
                any(),
                any(),
            )
        }

        viewModel.clearFilters()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasFilters)
        assertEquals(LibrarySort.NAME_ASC, viewModel.uiState.value.query.sort)
    }

    private fun document(id: String) = Document(
        id = id,
        contentHash = "",
        name = "$id.pdf",
        type = DocType.PDF,
        createdAt = 1L,
    )
}
