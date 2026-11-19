package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.model.OutboxOperation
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
internal class DatabaseModuleTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `processing and outbox repositories are wired over the database`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("j1", "PARSE", "QUEUED"))
        val jobs = DatabaseModule.provideProcessingJobRepository(
            DatabaseModule.provideProcessingJobDao(db),
        )
        assertEquals(listOf("j1"), jobs.observeJobs("d1").first().map { it.id })

        val outbox = DatabaseModule.provideSyncOutboxRepository(
            DatabaseModule.provideSyncOperationDao(db),
        )
        val operation = OutboxOperation("o1", "DOCUMENT", "d1", "PUT", createdAt = 1L)
        outbox.enqueue(operation, null)
        assertEquals(listOf("o1"), outbox.observePending().first().map { it.id })
        assertEquals(1, db.syncOperationDao().countByStatus(SyncOperationStatus.PENDING.name))
    }
}
