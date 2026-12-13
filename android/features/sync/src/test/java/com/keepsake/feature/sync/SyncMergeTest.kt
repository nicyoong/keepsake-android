package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.RoomSyncOutboxRepository
import com.keepsake.core.database.SyncConflictEntity
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncMergeTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val resolver by lazy {
        ConflictResolver(db, RoomSyncOutboxRepository(db.syncOperationDao()), Json)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a merged payload updates the document and queues the merge`() = runTest {
        db.documentDao().upsert(
            DocumentEntity(
                id = "d1", contentHash = "hash", name = "lease.pdf", title = "Local",
                mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/lease.pdf",
                type = "PDF", state = "READY", summary = null, checksum = null,
                createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
                syncStatus = "PENDING", version = 1, syncId = "s1",
            ),
        )
        db.syncConflictDao().insert(
            SyncConflictEntity(
                id = "c1", resourceType = "DOCUMENT", resourceId = "d1",
                localPayload = """{"title":"Local"}""",
                serverPayload = """{"title":"Server"}""",
                baseVersion = 1, serverVersion = 2, changedFields = "title", createdAt = 2_000L,
            ),
        )

        assertTrue(resolver.resolveMerged("c1", """{"title":"Merged"}""", 9_000L))

        assertEquals("Merged", db.documentDao().byId("d1")!!.title)
        assertEquals("RESOLVED_MERGED", db.syncConflictDao().byId("c1")!!.status)
        val queued = db.syncOperationDao().nextBatch(10).single()
        assertTrue(queued.payload!!.contains("Merged"))
        assertEquals(2L, queued.baseServerVersion)
    }

    @Test
    fun `an unknown conflict cannot be merged`() = runTest {
        assertTrue(!resolver.resolveMerged("missing", "{}", 1L))
    }
}
