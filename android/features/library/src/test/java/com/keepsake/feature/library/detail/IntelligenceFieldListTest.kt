package com.keepsake.feature.library.detail
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import com.keepsake.domain.intelligence.FieldAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IntelligenceFieldListTest {
    @get:Rule
    val compose = createComposeRule()
    @Test
    fun `a field shows its value evidence and confirm action`() {
        var action: FieldAction? = null
        val field = ExtractedField(
            "d1:f:total_amount:1", "d1", "total_amount", "Total amount", 1, "1,250.00", "1250.00",
            "MYR", Confidence.HIGH, ExtractionMethod.PATTERN,
            evidence = Evidence(2, "d1:c1", 4, 20, "Total RM 1,250.00"),
        )
        compose.setContent {
            KeepsakeTheme {
                IntelligenceFieldList(listOf(field)) { _, chosen, _ -> action = chosen }
            }
        }
        compose.onNodeWithText("Page 2: Total RM 1,250.00").assertExists()
        compose.onNodeWithText("Confirm").performClick()
        assertEquals(FieldAction.CONFIRM, action)
    }
}
