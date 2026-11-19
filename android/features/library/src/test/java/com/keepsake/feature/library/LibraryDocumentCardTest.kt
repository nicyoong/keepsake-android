package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryDocumentCardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the title and handles a click`() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                LibraryDocumentCard(
                    document = Document("d1", "", "lease.pdf", DocType.PDF, 0L, title = "Lease 2024"),
                    selected = false,
                    onClick = { clicked = true },
                    onLongClick = {},
                )
            }
        }
        compose.onNodeWithText("Lease 2024").performClick()
        assertTrue(clicked)
    }
}
