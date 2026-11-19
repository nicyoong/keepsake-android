package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DocumentDetailScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the document metadata is shown`() {
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1_000L)
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(DocumentDetailUiState(document, isLoading = false))
            }
        }

        compose.onNodeWithText("lease.pdf").assertExists()
        compose.onNodeWithText("PDF").assertExists()
    }
}
