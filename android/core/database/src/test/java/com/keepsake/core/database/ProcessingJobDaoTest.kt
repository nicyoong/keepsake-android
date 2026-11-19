package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
        assertEquals(3, stored.maxAttempts)
    }

    @Test
    fun `jobs are observed per document and by status`() = runTest {
        db.documentDao().upsert(doc("d1"))
        jobs.upsert(job("j1", "PARSE", "QUEUED"))
        jobs.upsert(job("j2", "EMBED", "RUNNING"))

        assertEquals(listOf("j1", "j2"), jobs.observeForDocument("d1").first().map { it.id })
        assertEquals(listOf("j2"), jobs.observeByStatus("RUNNING").first().map { it.id })
        assertEquals(1, jobs.countByStatus("QUEUED"))
    }

    @Test
    fun `a failed attempt records the error and increments attempts`() = runTest {
        db.documentDao().upsert(doc("d1"))
        jobs.upsert(job("j1", "PARSE", "QUEUED"))

        jobs.recordAttempt("j1", "FAILED", 1, "unreadable pdf", 5_000L)

        val stored = jobs.byId("j1")!!
        assertEquals("FAILED", stored.status)
        assertEquals(1, stored.attemptCount)
        assertEquals("unreadable pdf", stored.lastError)
        assertEquals(5_000L, stored.updatedAt)
    }

    @Test
    fun `deleting a document removes its jobs`() = runTest {
        db.documentDao().upsert(doc("d1"))
        jobs.upsert(job("j1", "PARSE", "QUEUED"))

        db.documentDao().delete("d1")

        assertEquals(0, jobs.countByStatus("QUEUED"))
    }
}

internal fun job(id: String, type: String, status: String) = ProcessingJobEntity(
    id = id,
    documentId = "d1",
    jobType = type,
    status = status,
    attemptCount = 0,
    maxAttempts = 3,
    lastError = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
)
