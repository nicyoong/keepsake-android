package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingStage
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
internal class RoomProcessingJobRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy { RoomProcessingJobRepository(db.processingJobDao()) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a job is created once and read back by id`() = runTest {
        db.documentDao().upsert(doc("d1"))
        val model = com.keepsake.core.model.ProcessingJob(
            id = "j1",
            documentId = "d1",
            type = ProcessingJobType.PARSE,
            status = ProcessingJobStatus.QUEUED,
        )

        assertEquals(true, repository.create(model))
        assertEquals(false, repository.create(model))
        assertEquals(ProcessingJobType.PARSE, repository.byId("j1")?.type)
        assertEquals(1, db.processingJobDao().countByStatus("QUEUED"))
    }

    @Test
    fun `a status change keeps the attempt count`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("j1", "PARSE", "QUEUED"))

        assertEquals(true, repository.updateStatus("j1", ProcessingJobStatus.SUCCEEDED, null, 8L))
        val job = repository.byId("j1")!!
        assertEquals(ProcessingJobStatus.SUCCEEDED, job.status)
        assertEquals(0, job.attemptCount)
        assertEquals(8L, job.updatedAt)
        assertEquals(false, repository.updateStatus("gone", ProcessingJobStatus.FAILED, "x", 9L))
    }

    @Test
    fun `the newest job of a type is selected`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("old", "EXTRACT", "FAILED"))
        db.processingJobDao().upsert(job("new", "EXTRACT", "QUEUED").copy(id = "new", createdAt = 2_000L))

        assertEquals("new", repository.latest("d1", ProcessingJobType.EXTRACT)?.id)
        assertEquals(null, repository.latest("d1", ProcessingJobType.EMBED))
    }

    @Test
    fun `restarting a job clears its attempts and error`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(
            job("j1", "EXTRACT", "FAILED").copy(attemptCount = 2, lastError = "bad", startedAt = 5L),
        )

        assertEquals(true, repository.restart("j1", 9L))
        val job = repository.byId("j1")!!
        assertEquals(ProcessingJobStatus.QUEUED, job.status)
        assertEquals(0, job.attemptCount)
        assertEquals(null, job.lastError)
        assertEquals(null, job.startedAt)
        assertEquals(9L, job.updatedAt)
    }

    @Test
    fun `progress records the stage, start and failure details`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("j1", "EXTRACT", "QUEUED"))

        repository.updateProcessing(
            "j1", ProcessingStage.EXTRACTING_TEXT, ProcessingJobStatus.RUNNING,
            error = null, at = 7L,
        )
        var job = repository.byId("j1")!!
        assertEquals("EXTRACTING_TEXT", job.stage)
        assertEquals(ProcessingJobStatus.RUNNING, job.status)
        assertEquals(7L, job.startedAt)
        repository.updateProcessing(
            "j1", ProcessingStage.FAILED, ProcessingJobStatus.FAILED,
            ProcessingError.CorruptDocument("bad xref"), at = 9L,
        )
        job = repository.byId("j1")!!
        assertEquals(7L, job.startedAt)
        assertEquals(9L, job.completedAt)
        assertEquals("CORRUPT_DOCUMENT", job.errorCategory)
        assertEquals(false, job.recoverable)
        assertEquals("bad xref", job.lastError)
    }

    @Test
    fun `jobs map to domain types and filter by status`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("j2", "EMBED", "RUNNING"))
        val running = repository.observeByStatus(ProcessingJobStatus.RUNNING).first()
        assertEquals(listOf("j2"), running.map { it.id })
        assertEquals(ProcessingJobType.EMBED, running.single().type)
        assertEquals("d1", running.single().documentId)
    }
}
