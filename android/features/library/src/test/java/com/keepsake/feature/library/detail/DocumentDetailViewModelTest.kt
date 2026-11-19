package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.TagRepository
import com.keepsake.domain.usecase.DeleteDocument
import com.keepsake.domain.usecase.GetDocumentById
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DocumentDetailViewModelTest {

    private val store = mockk<DocumentRepository>()
    private val tags = mockk<TagRepository>()

    private fun viewModel() = DocumentDetailViewModel(
        SavedStateHandle(mapOf(ARGUMENT_ID to "d1")),
        GetDocumentById(store),
        DeleteDocument(store),
        tags,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @Test
    fun `a stored document is shown`() = runTest {
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.byId("d1") } returns document

        coEvery { tags.observeTagsForDocument("d1") } returns flowOf(listOf(Tag("t1", "rent")))

        val state = viewModel().uiState.first { !it.isLoading }

        assertEquals(document, state.document)
        assertEquals(listOf("rent"), state.tags.map { it.name })
    }

    @Test
    fun `deleting the document reports that it is gone`() = runTest {
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.byId("d1") } returns document
        coEvery { store.softDelete("d1", any()) } returns true
        coEvery { tags.observeTagsForDocument("d1") } returns flowOf(emptyList())

        val viewModel = viewModel()
        viewModel.uiState.first { !it.isLoading }

        viewModel.delete()

        viewModel.events.first()
    }
}
