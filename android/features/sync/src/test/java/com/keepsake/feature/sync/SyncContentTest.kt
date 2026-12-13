package com.keepsake.feature.sync

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.database.SyncConflictEntity
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val conflict = SyncConflictEntity(
        id = "c1",
        resourceType = "DOCUMENT",
        resourceId = "d1",
        localPayload = """{"title":"Local"}""",
        serverPayload = """{"title":"Server"}""",
        baseVersion = 1,
        serverVersion = 2,
        changedFields = "title",
        createdAt = 1L,
    )
    private val state = SyncUiState(
        status = SyncStatusView(
            state = "SYNCED",
            lastSuccessAt = 1L,
            pendingOperations = 2,
            openConflicts = 1,
            errorCategory = "offline",
        ),
        conflicts = listOf(conflict),
    )

    @Test
    fun `the screen shows status and every conflict`() {
        compose.setContent {
            KeepsakeTheme { SyncContent(state, {}, {}, {}) }
        }
        compose.onNodeWithText("SYNCED").assertIsDisplayed()
        compose.onNodeWithText("Pending operations: 2").assertIsDisplayed()
        compose.onNodeWithText("Conflicts: 1").assertIsDisplayed()
        compose.onNodeWithText("Last error: offline").assertIsDisplayed()
        compose.onNodeWithText("DOCUMENT d1").assertExists()
        compose.onNodeWithText("""{"title":"Local"}""").assertExists()
    }

    @Test
    fun `the sync button requests a sync`() {
        var synced = 0
        compose.setContent {
            KeepsakeTheme { SyncContent(state, { synced++ }, {}, {}) }
        }
        compose.onNodeWithText("Sync now").performClick()
        assertEquals(1, synced)
    }

    @Test
    fun `conflict buttons report their choice`() {
        var local = ""
        var server = ""
        compose.setContent {
            KeepsakeTheme { SyncContent(state, {}, { local = it }, { server = it }) }
        }
        compose.onNodeWithText("Keep local").performScrollTo().performClick()
        compose.onNodeWithText("Keep server").performScrollTo().performClick()
        assertEquals("c1", local)
        assertEquals("c1", server)
    }
}
