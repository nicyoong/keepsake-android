package com.keepsake.feature.ingest

import com.keepsake.core.model.Document
import com.keepsake.core.ui.UiState
import com.keepsake.domain.DocumentRepository
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngestViewModelTest {

    @Test
    fun `load moves the view model to a ready empty list`() {
        val viewModel = IngestViewModel(mockk<DocumentRepository>(relaxed = true))
        assertTrue(viewModel.state.value is UiState.Loading)
        viewModel.load()
        assertEquals(UiState.Ready(emptyList<Document>()), viewModel.state.value)
    }
}
