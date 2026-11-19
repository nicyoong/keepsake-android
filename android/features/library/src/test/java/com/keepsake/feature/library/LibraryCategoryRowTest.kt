package com.keepsake.feature.library

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryCategoryRowTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `selects a type from the category chips`() {
        var chosen: DocType? = DocType.PDF
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                LibraryCategoryRow(selected = null, onSelect = { chosen = it })
            }
        }

        compose.onNodeWithText("All").assertIsSelected()
        compose.onNodeWithText("Spreadsheet").performClick()

        assertEquals(DocType.XLSX, chosen)
    }
}
