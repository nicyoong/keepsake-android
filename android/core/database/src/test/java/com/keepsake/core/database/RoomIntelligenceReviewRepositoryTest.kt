package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.FieldAction
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomIntelligenceReviewRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository get() = RoomIntelligenceReviewRepository(db.documentAnalysisDao(), db.extractedFieldDao())
    @After
    fun tearDown() = db.close()
    private suspend fun seed() {
        db.documentDao().upsertAll(listOf(doc("d1"), doc("d2")))
        db.extractedFieldDao().upsertAll(
            listOf(
                ExtractionFixture.field("d1:f:total_amount:1"),
                ExtractionFixture.field("d1:f:invoice_number:1", documentId = "d2"),
            ),
        )
    }
    @Test
    fun `confirm and edit change field status and value`() = runTest {
        seed()
        assertTrue(repository.reviewField("d1", "d1:f:total_amount:1", FieldAction.CONFIRM, at = 2))
        assertTrue(repository.reviewField("d1", "d1:f:total_amount:1", FieldAction.EDIT, "9.99", 3))
        val stored = db.extractedFieldDao().byId("d1:f:total_amount:1")!!
        assertEquals("EDITED", stored.status)
        assertEquals("9.99", stored.value)
    }
    @Test
    fun `a field from another document is not reviewed`() = runTest {
        seed()
        assertFalse(repository.reviewField("d1", "d1:f:invoice_number:1", FieldAction.REJECT, at = 2))
        assertFalse(repository.reviewField("d1", "d1:f:total_amount:1", FieldAction.EDIT, " ", 2))
    }

    @Test
    fun `a category correction is stored as user reviewed`() = runTest {
        seed()
        db.documentAnalysisDao().upsert(ExtractionFixture.analysis("d1"))
        assertTrue(repository.correctCategory("d1", DocumentCategory.RECEIPT, 4))
        val stored = db.documentAnalysisDao().byDocument("d1")!!
        assertEquals("RECEIPT", stored.category)
        assertEquals("USER", stored.categoryMethod)
        assertEquals(false, stored.reviewRequired)
    }
}
