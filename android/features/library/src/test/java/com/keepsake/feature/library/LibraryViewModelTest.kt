package com.keepsake.feature.library

import com.keepsake.core.common.Result
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.usecase.ObserveLibraryCount
import com.keepsake.domain.library.LibrarySort
import com.keepsake.domain.usecase.DeleteDocuments
import com.keepsake.domain.usecase.ObserveLibraryPage
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryViewModelTest {
    private val pages = mockk<ObserveLibraryPage>()
    private val counts = mockk<ObserveLibraryCount>()
    private val delete = mockk<DeleteDocuments>()

    private fun TestScope.create(): LibraryViewModel {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        return LibraryViewModel(pages, counts, delete)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `publishes the first page of documents`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))
        every { counts(any()) } returns flowOf(1)

        val viewModel = create()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf("d1"), viewModel.uiState.value.documents.map { it.id })
        assertEquals(1, viewModel.uiState.value.totalCount)
    }

    @Test
    fun `switches view mode and toggles selection`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))
        every { counts(any()) } returns flowOf(1)
        val viewModel = create()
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
        val viewModel = create()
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

    @Test
    fun `deleting the selection clears it and reports the count`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))
        every { counts(any()) } returns flowOf(1)
        coEvery { delete(any(), any()) } returns Result.Success(1)
        val viewModel = create()
        advanceUntilIdle()
        viewModel.toggleSelection("d1")

        val event = async { viewModel.events.first() }
        viewModel.deleteSelected()
        advanceUntilIdle()

        assertEquals(LibraryUiEvent.Deleted(1), event.await())
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `load more asks for a larger page`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(emptyList())
        every { counts(any()) } returns flowOf(0)
        val viewModel = create()
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        verify { pages(any(), LibraryViewModel.PAGE_SIZE * 2, any()) }
    }

    private fun document(id: String) = Document(
        id = id,
        contentHash = "",
        name = "$id.pdf",
        type = DocType.PDF,
        createdAt = 1L,
    )
}
