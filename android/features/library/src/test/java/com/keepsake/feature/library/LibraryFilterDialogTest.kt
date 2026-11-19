package com.keepsake.feature.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.library.LibraryDateRange
import com.keepsake.domain.library.LibraryFilter
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LibraryFilterDialogTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `choosing a type reports it`() {
        var type: DocType? = null
        var status: IngestState? = null
        var range: LibraryDateRange? = null
        var cleared = false
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                LibraryFilterDialog(
                    filter = LibraryFilter(),
                    onTypeChange = { type = it },
                    onStatusChange = { status = it },
                    onDateChange = { range = it },
                    onClearAll = { cleared = true },
                    onDismiss = {},
                )
            }
        }

        compose.onNodeWithText("Markdown").performClick()
        compose.onNodeWithText("Ready").performClick()
        compose.onNodeWithText("Last 30 days").performClick()
        compose.onNodeWithText("Clear all").performScrollTo().performClick()

        assertEquals(DocType.MD, type)
        assertEquals(IngestState.READY, status)
        assertEquals(LibraryDateRange.LAST_MONTH, range)
        assertEquals(true, cleared)
    }
}
