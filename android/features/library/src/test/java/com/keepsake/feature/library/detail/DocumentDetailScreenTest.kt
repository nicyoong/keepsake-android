package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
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
                DocumentDetailScreen(
                    DocumentDetailUiState(
                        document = document,
                        tags = listOf(Tag("t1", "rent")),
                        isLoading = false,
                    ),
                )
            }
        }

        compose.onNodeWithText("lease.pdf").assertExists()
        compose.onNodeWithText("PDF").assertExists()
        compose.onNodeWithText("rent").assertExists()
        compose.onNodeWithText("The file is not available on this device").assertExists()
    }

    @Test
    fun `the document can be deleted from its detail`() {
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1_000L)
        var deleted = false
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    state = DocumentDetailUiState(document, isLoading = false),
                    onDelete = { deleted = true },
                )
            }
        }

        compose.onNodeWithText("Delete document").performClick()

        assertTrue(deleted)
    }
}
