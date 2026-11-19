package com.keepsake.app.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun startsWithEmptyHonestState() {
        val viewModel = HomeViewModel()

        assertEquals(HomeUiState(), viewModel.uiState.value)
        assertEquals(0, viewModel.uiState.value.documentsSaved)
    }
}
