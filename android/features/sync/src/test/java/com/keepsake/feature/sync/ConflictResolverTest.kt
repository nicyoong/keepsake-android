package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.RoomSyncOutboxRepository
import com.keepsake.core.database.SyncConflictEntity
import kotlinx.coroutines.flow.first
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
internal class ConflictResolverTest {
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
    fun `keeping local queues the local payload on the server base`() = runTest {
        seed()

        assertTrue(resolver.keepLocal("c1", 9_000L))

        val queued = db.syncOperationDao().nextBatch(10).single()
        assertEquals("s1", queued.syncId)
        assertEquals(2L, queued.baseServerVersion)
        assertTrue(queued.payload!!.contains("Local"))
        assertEquals("RESOLVED_LOCAL", db.syncConflictDao().byId("c1")!!.status)
    }

    @Test
    fun `keeping server adopts its payload and version`() = runTest {
        seed()

        assertTrue(resolver.keepServer("c1", 9_000L))

        val document = db.documentDao().byId("d1")!!
        assertEquals("Server", document.title)
        assertEquals(2L, document.serverVersion)
        assertEquals("RESOLVED_SERVER", db.syncConflictDao().byId("c1")!!.status)
        assertTrue(db.syncOperationDao().nextBatch(10).isEmpty())
    }

    private suspend fun seed() {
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
                localPayload = "{\"title\":\"Local\"}",
                serverPayload = "{\"title\":\"Server\"}",
                baseVersion = 1, serverVersion = 2, changedFields = "title", createdAt = 2_000L,
            ),
        )
        assertEquals(1, db.syncConflictDao().observeOpenCount().first())
    }
}
