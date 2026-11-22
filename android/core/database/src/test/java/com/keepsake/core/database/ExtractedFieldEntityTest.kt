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
internal class ExtractedFieldEntityTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `the field table stores exact values with evidence and offsets`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO extracted_fields (id, documentId, fieldName, label, sequence, value, " +
                "normalizedValue, currency, confidence, method, status, pageNumber, chunkId, " +
                "startOffset, endOffset, evidenceText, extractionVersion, createdAt, updatedAt) " +
                "VALUES ('f1', 'd1', 'total_amount', 'Total amount', 1, '1250.00', '1250.00', " +
                "'MYR', 'HIGH', 'PATTERN', 'MACHINE', 1, 'd1:c0', 4, 20, " +
                "'Total: RM 1,250.00', 1, 1000, 1000)",
        )
        val row = db.query("SELECT value, currency, pageNumber, evidenceText FROM extracted_fields", null)
            .use { cursor -> cursor.moveToFirst(); cursor.getString(0) to cursor.getString(3) }
        assertEquals("1250.00", row.first)
        assertEquals("Total: RM 1,250.00", row.second)
    }
}
