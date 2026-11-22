package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class ExtractionRunDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }
    private val runs get() = db.extractionRunDao()

    @After
    fun tearDown() = db.close()

    private fun run(version: Int, status: String = "SUCCEEDED") = ExtractionRunEntity(
        id = "d1:run:$version",
        documentId = "d1",
        extractionVersion = version,
        extractorVersion = "intelligence-1",
        status = status,
        fieldCount = 3,
        eventCount = 1,
        entityCount = 2,
        errorCategory = if (status == "FAILED") "NO_TEXT" else null,
        startedAt = 1_000L,
        completedAt = 1_100L,
    )

    @Test
    fun `the latest version grows with each recorded run`() = runTest {
        db.documentDao().upsert(doc("d1"))
        assertNull(runs.latestVersion("d1"))
        runs.upsert(run(1))
        runs.upsert(run(2, "FAILED"))
        assertEquals(2, runs.latestVersion("d1"))
        assertEquals(listOf(2, 1), runs.byDocument("d1").map { it.extractionVersion })
        assertEquals("NO_TEXT", runs.byDocument("d1").first().errorCategory)
    }

    @Test
    fun `a repeated version replaces its run instead of duplicating`() = runTest {
        db.documentDao().upsert(doc("d1"))
        runs.upsert(run(1))
        runs.upsert(run(1))
        assertEquals(1, runs.count("d1"))
    }
}
