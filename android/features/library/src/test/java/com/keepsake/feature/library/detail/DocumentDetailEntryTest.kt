package com.keepsake.feature.library.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.FieldAction
import com.keepsake.domain.intelligence.FieldNames
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DocumentDetailEntryTest {

    @get:Rule
    val compose = createComposeRule()

    private val field = ExtractedField(
        id = "f1",
        documentId = "d1",
        name = FieldNames.TOTAL,
        label = "Total",
        sequence = 1,
        value = "120.00",
        normalizedValue = "120.00",
        currency = "EUR",
        confidence = Confidence.HIGH,
        method = ExtractionMethod.RULE,
    )

    private val state = DocumentDetailUiState(
        document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L),
        intelligence = DocumentIntelligence(
            documentId = "d1",
            category = DocumentCategory.INVOICE,
            categoryConfidence = Confidence.HIGH,
            categoryMethod = ExtractionMethod.RULE,
            fields = listOf(field),
            extractorVersion = "test",
            extractionVersion = 1,
            updatedAt = 0,
        ),
        isLoading = false,
    )

    @Test
    fun `analyze and review actions reach the view model`() {
        val viewModel = mockk<DocumentDetailViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.events } returns emptyFlow()
        compose.setContent {
            KeepsakeTheme {
                DocumentDetailEntry(onBack = {}, viewModel = viewModel)
            }
        }

        compose.onNodeWithText("Re-analyze").performClick()
        verify { viewModel.analyze() }
        compose.onNodeWithText("Confirm").performScrollTo().performClick()
        verify { viewModel.review("f1", FieldAction.CONFIRM, null) }
    }
}
