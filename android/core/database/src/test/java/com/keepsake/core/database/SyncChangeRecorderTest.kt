package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncChangeRecorderTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val recorder by lazy {
        SyncChangeRecorder(db.documentDao(), RoomSyncOutboxRepository(db.syncOperationDao()))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a local edit assigns identity and queues metadata only`() = runTest {
        db.documentDao().upsert(document())

        recorder.document("d1", "UPSERT", 2_000L)

        val queued = db.syncOperationDao().nextBatch(10).single()
        assertEquals("d1", queued.entityId)
        assertEquals(0L, queued.baseServerVersion)
        assertNotNull(db.documentDao().byId("d1")!!.syncId)
        assertTrue(queued.payload!!.contains("Lease"))
        assertTrue(!queued.payload!!.contains("content"))
    }

    @Test
    fun `a deletion queues no document payload`() = runTest {
        db.documentDao().upsert(document())

        recorder.document("d1", "DELETE", 2_000L)

        val queued = db.syncOperationDao().nextBatch(10).single()
        assertEquals("DELETE", queued.operationType)
        assertNull(queued.payload)
    }

    private fun document() = DocumentEntity(
        id = "d1", contentHash = "hash", name = "lease.pdf", title = "Lease",
        mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/lease.pdf",
        type = "PDF", state = "READY", summary = null, checksum = null,
        createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
        syncStatus = "LOCAL", version = 1,
    )
}
