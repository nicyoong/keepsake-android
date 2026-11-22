package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomIntelligenceRepositoryFailureTest {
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
    fun `a failed run is recorded without replacing the analysis`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.documentAnalysisDao().upsert(ExtractionFixture.analysis("d1"))
        assertTrue(repository.recordFailure("d1", 2, "intelligence-1", "NO_TEXT", 5_000L))
        assertEquals(2, repository.latestVersion("d1"))
        val run = db.extractionRunDao().byDocument("d1").single()
        assertEquals("FAILED", run.status)
        assertEquals("NO_TEXT", run.errorCategory)
        assertEquals(1, db.documentAnalysisDao().byDocument("d1")!!.extractionVersion)
    }
}
