package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class ExtractionRunEntityTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `the run table keeps both versions and counts`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO extraction_runs (id, documentId, extractionVersion, extractorVersion, " +
                "status, fieldCount, eventCount, entityCount, errorCategory, startedAt, completedAt) " +
                "VALUES ('d1:run:1', 'd1', 1, 'intelligence-1', 'SUCCEEDED', 4, 2, 3, NULL, 10, 20)",
        )
        val row = db.query(
            "SELECT extractionVersion, extractorVersion, fieldCount FROM extraction_runs",
            null,
        ).use { cursor -> cursor.moveToFirst(); Triple(cursor.getInt(0), cursor.getString(1), cursor.getInt(2)) }
        assertEquals(Triple(1, "intelligence-1", 4), row)
    }
}
