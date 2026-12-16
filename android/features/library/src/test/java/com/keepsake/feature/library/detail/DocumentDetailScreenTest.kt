package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.Chunk
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.Tag
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.processing.PageText
import com.keepsake.domain.processing.ProcessingStage
import com.keepsake.domain.processing.TextSource
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind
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

    private val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1_000L)

    @Test
    fun `the document metadata is shown`() {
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
    fun `extracted page text is shown with its page and ocr mark`() {
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    DocumentDetailUiState(
                        document = document,
                        pages = listOf(
                            PageText(1, "Embedded lease text", TextSource.EMBEDDED),
                            PageText(2, "Scanned signature page", TextSource.OCR),
                        ),
                        chunks = listOf(Chunk("c1", "d1", 0, 2, null, "x", 0, 1, null, 1L)),
                        isLoading = false,
                    ),
                )
            }
        }

        compose.onNodeWithText("Embedded lease text").assertExists()
        compose.onNodeWithText("Page 1, 0 chunks", substring = true).assertExists()
        compose.onNodeWithText("Page 2, OCR, 1 chunks", substring = true).assertExists()
        compose.onNodeWithText("Scanned signature page").assertExists()
    }

    @Test
    fun `a failed processing offers a retry`() {
        var retried = false
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    state = DocumentDetailUiState(
                        document = document,
                        processing = ProcessingUiState(
                            stage = ProcessingStage.FAILED,
                            progress = 0f,
                            isRunning = false,
                            error = "Stored file failed validation",
                            errorCategory = "CORRUPT_DOCUMENT",
                            canRetry = true,
                        ),
                        isLoading = false,
                    ),
                    onRetry = { retried = true },
                )
            }
        }

        compose.onNodeWithText("Failed").assertExists()
        compose.onNodeWithText("Stored file failed validation").assertExists()
        compose.onNodeWithText("Retry processing").performScrollTo().performClick()

        assertTrue(retried)
    }

    @Test
    fun `cross document findings show both values and the other document`() {
        val finding = ReconciliationFinding(
            ReconciliationKind.CONFLICTING_AMOUNT,
            IssueSeverity.REVIEW,
            "total_amount",
            "Total amount differs: 120.00 and 130.00",
            FieldReference("d1", "f1", "total_amount", "Total amount", "120.00", "EUR"),
            FieldReference("d2", "f2", "total_amount", "Total amount", "130.00", "EUR"),
        )
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    state = DocumentDetailUiState(
                        document = document,
                        findings = listOf(finding),
                        findingTitles = mapOf("d2" to "bill.pdf"),
                        isLoading = false,
                    ),
                )
            }
        }

        compose.onNodeWithText("Conflicting amount").assertExists()
        compose.onNodeWithText("Total amount: 120.00 EUR (this document)").assertExists()
        compose.onNodeWithText("Total amount: 130.00 EUR (bill.pdf)").assertExists()
    }

    @Test
    fun `a findings load error replaces the empty state`() {
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    state = DocumentDetailUiState(
                        document = document,
                        findingsErrorMessage = "Could not load related findings",
                        isLoading = false,
                    ),
                )
            }
        }

        compose.onNodeWithText("Could not load related findings").assertExists()
        compose.onNodeWithText(
            "No shared identifiers or conflicting values with other analyzed documents.",
        ).assertDoesNotExist()
    }

    @Test
    fun `the document can be deleted from its detail`() {
        var deleted = false
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailScreen(
                    state = DocumentDetailUiState(document, isLoading = false),
                    onDelete = { deleted = true },
                )
            }
        }

        compose.onNodeWithText("Delete document").performScrollTo().performClick()

        assertTrue(deleted)
    }
}
