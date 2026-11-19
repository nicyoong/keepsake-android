package com.keepsake.core.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeDocumentItemTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun documentItemInvokesClick() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDocumentItem(
                    title = "Annual report",
                    metadata = "PDF, 12 pages",
                    onClick = { clicked = true },
                )
            }
        }

        compose.onNodeWithText("Annual report").performClick()
        assertTrue(clicked)
    }

    @Test
    fun documentItemInvokesLongClick() {
        var longClicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDocumentItem(
                    title = "Annual report",
                    metadata = "PDF, 12 pages",
                    onLongClick = { longClicked = true },
                )
            }
        }

        compose.onNodeWithText("Annual report").performTouchInput { longClick() }
        assertTrue(longClicked)
    }
}
