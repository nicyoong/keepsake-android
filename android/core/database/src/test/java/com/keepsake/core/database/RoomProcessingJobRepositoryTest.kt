package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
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
    fun `jobs map to domain types and filter by status`() = runTest {
        db.documentDao().upsert(doc("d1"))
        db.processingJobDao().upsert(job("j2", "EMBED", "RUNNING"))
        val running = repository.observeByStatus(ProcessingJobStatus.RUNNING).first()
        assertEquals(listOf("j2"), running.map { it.id })
        assertEquals(ProcessingJobType.EMBED, running.single().type)
        assertEquals("d1", running.single().documentId)
    }
}
