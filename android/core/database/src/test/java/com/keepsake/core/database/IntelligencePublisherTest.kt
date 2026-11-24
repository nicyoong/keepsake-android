package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ExtractionMethod
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class IntelligencePublisherTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
        ).build()
    }
    private val publisher get() = IntelligencePublisher(
        db, db.documentAnalysisDao(), db.extractedFieldDao(), db.eventDao(),
        db.entityDao(), db.documentEntityDao(), db.extractionRunDao(), db.documentDao(),
        GraphRelationshipPublisher(db.graphRelationshipDao(), db.entityDao(), db.documentEntityDao()),
    )
    @After
    fun tearDown() = db.close()
    private fun result(version: Int = 1) = DocumentIntelligence(
        documentId = "d1",
        category = DocumentCategory.INVOICE,
        categoryConfidence = Confidence.HIGH,
        categoryMethod = ExtractionMethod.RULE,
        fields = emptyList(),
        extractorVersion = "intelligence-1",
        extractionVersion = version,
        updatedAt = version * 1_000L,
    )
    @Test
    fun `publishing stores the analysis and records a successful run`() = runTest {
        db.documentDao().upsert(doc("d1"))
        assertEquals(true, publisher.publish(result(2)))
        val analysis = db.documentAnalysisDao().byDocument("d1")!!
        assertEquals("INVOICE", analysis.category)
        assertEquals(2, analysis.extractionVersion)
        assertEquals(2, db.extractionRunDao().latestVersion("d1"))
        assertEquals("SUCCEEDED", db.extractionRunDao().byDocument("d1").single().status)
    }

    @Test
    fun `a confirmed field survives a later machine analysis`() = runTest {
        db.documentDao().upsert(doc("d1"))
        val field = ExtractionFixture.field("d1:f:total_amount:1").toDomain()
        publisher.publish(result(1).copy(fields = listOf(field)))
        db.extractedFieldDao().updateStatus(field.id, "CONFIRMED", 2_000L)
        publisher.publish(result(2))
        val stored = db.extractedFieldDao().byDocument("d1").single()
        assertEquals("CONFIRMED", stored.status)
        assertEquals(2, db.documentAnalysisDao().byDocument("d1")!!.extractionVersion)
    }
}
