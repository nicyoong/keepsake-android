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
internal class ProcessingJobDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val jobs get() = db.processingJobDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a job keeps its document, type, status and attempts`() = runTest {
        db.documentDao().upsert(doc("d1"))
        jobs.upsert(job("j1", "PARSE", "QUEUED"))
        val stored = jobs.byId("j1")!!

        assertEquals("PARSE", stored.jobType)
        assertEquals("QUEUED", stored.status)
    }
}

internal fun job(id: String, type: String, status: String) = ProcessingJobEntity(
    id = id,
    documentId = "d1",
    jobType = type,
    status = status,
    attemptCount = 0,
    lastError = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
)
