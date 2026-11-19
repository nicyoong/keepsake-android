package com.keepsake.feature.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.usecase.ObserveLibraryPage
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Before
import org.junit.Test

class LibraryViewModelTest {
    private val pages = mockk<ObserveLibraryPage>()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `publishes the first page of documents`() = runTest {
        every { pages(any(), any(), any()) } returns flowOf(listOf(document("d1")))

        val viewModel = LibraryViewModel(pages)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf("d1"), viewModel.uiState.value.documents.map { it.id })
    }

    private fun document(id: String) = Document(
        id = id,
        contentHash = "",
        name = "$id.pdf",
        type = DocType.PDF,
        createdAt = 1L,
    )
}
