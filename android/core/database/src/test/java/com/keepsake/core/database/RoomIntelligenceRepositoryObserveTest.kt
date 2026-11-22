package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.ExtractionMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomIntelligenceRepositoryObserveTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
        ).build()
    }
    private val repository get() = RoomIntelligenceRepository(
        db, db.documentAnalysisDao(), db.extractedFieldDao(), db.eventDao(),
        db.entityDao(), db.documentEntityDao(), db.extractionRunDao(),
    )
    @After
    fun tearDown() = db.close()
    @Test
    fun `a published analysis is observed with its fields`() = runTest {
        db.documentDao().upsert(doc("d1"))
        val field = ExtractedField(
            "d1:f:total_amount:1", "d1", "total_amount", "Total amount", 1, "9.99", "9.99",
            confidence = Confidence.HIGH, method = ExtractionMethod.PATTERN,
        )
        val result = DocumentIntelligence(
            "d1", DocumentCategory.RECEIPT, Confidence.HIGH, ExtractionMethod.RULE,
            fields = listOf(field), extractorVersion = "intelligence-1",
            extractionVersion = 1, updatedAt = 1_000L,
        )
        repository.publish(result)
        val stored = repository.observe("d1").first()!!
        assertEquals(DocumentCategory.RECEIPT, stored.category)
        assertEquals("total_amount", stored.fields.single().name)
        assertEquals(1, repository.latestVersion("d1"))
    }
}
