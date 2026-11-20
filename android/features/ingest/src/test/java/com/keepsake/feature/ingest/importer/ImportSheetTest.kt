package com.keepsake.feature.ingest.importer

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ImportSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val state = ImportUiState(
        items = listOf(
            ImportItem("a", "lease.pdf", ImportStatus.IMPORTED),
            ImportItem("b", "receipt.png", ImportStatus.DUPLICATE, message = "Already in your library: Receipt"),
            ImportItem("c", "scan.pdf", ImportStatus.FAILED, message = "The file could not be read"),
        ),
    )

    @Test
    fun `every file reports its outcome`() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                ImportSheetContent(state = state, onCancel = {}, onDismiss = {})
            }
        }

        compose.onNodeWithText("lease.pdf").assertIsDisplayed()
        compose.onNodeWithText("Imported").assertIsDisplayed()
        compose.onNodeWithText("Already saved").assertIsDisplayed()
        compose.onNodeWithText("The file could not be read").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `finishing closes the sheet`() {
        var dismissed = false
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                ImportSheetContent(state = state, onCancel = {}, onDismiss = { dismissed = true })
            }
        }

        compose.onNodeWithText("Done").performClick()

        assertTrue(dismissed)
    }
}
