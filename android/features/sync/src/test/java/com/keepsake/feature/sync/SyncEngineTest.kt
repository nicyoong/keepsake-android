package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.SyncOperationEntity
import com.keepsake.core.database.SyncStateEntity
import com.keepsake.core.network.ApiCaller
import com.keepsake.core.network.DeviceDto
import com.keepsake.core.network.RegisterDeviceRequestDto
import com.keepsake.core.network.SyncChangeDto
import com.keepsake.core.network.SyncConflictDto
import com.keepsake.core.network.SyncOutcomeDto
import com.keepsake.core.network.SyncPullResponseDto
import com.keepsake.core.network.SyncPushRequestDto
import com.keepsake.core.network.SyncPushResponseDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
internal class SyncEngineTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val remote = FakeRemote()
    private val engine by lazy { SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true }) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `an accepted push clears the outbox and records the version`() = runTest {
        seed("d1", "s1")
        enqueue("op-1", "d1", "s1")
        remote.pushed = SyncPushResponseDto(
            listOf(SyncOutcomeDto("op-1", "ACCEPTED", 1)), "2026-01-01T00:00:00Z",
        )
        remote.pages.add(SyncPullResponseDto(emptyList(), "cursor-1", false, 1))

        val result = engine.sync(now = 5_000L)

        assertEquals(SyncEngine.UP_TO_DATE, result.state)
        assertEquals(1L, db.documentDao().byId("d1")!!.serverVersion)
        assertTrue(db.syncOperationDao().nextBatch(10).isEmpty())
        assertEquals("cursor-1", db.syncStateDao().get()!!.cursor)
    }

    @Test
    fun `a conflict keeps local and server payloads for review`() = runTest {
        seed("d1", "s1")
        enqueue("op-1", "d1", "s1")
        remote.pushed = SyncPushResponseDto(
            listOf(
                SyncOutcomeDto(
                    "op-1", "CONFLICT", 2,
                    SyncConflictDto(
                        "DOCUMENT", "s1", 0, 2,
                        serverPayload = mapOf("title" to "Server"),
                        clientPayload = mapOf("title" to "Local"),
                        changedFields = setOf("title"),
                    ),
                ),
            ),
            "2026-01-01T00:00:00Z",
        )
        remote.pages.add(SyncPullResponseDto(emptyList(), "c1", false, 2))

        val result = engine.sync(now = 5_000L)

        assertEquals(SyncEngine.CONFLICTS, result.state)
        assertEquals(1, result.openConflicts)
        val conflict = db.syncConflictDao().observeOpen().first().single()
        assertTrue(conflict.localPayload.contains("Local"))
        assertTrue(conflict.serverPayload.contains("Server"))
        assertTrue(db.syncOperationDao().nextBatch(10).isEmpty())
    }

    @Test
    fun `a pulled page creates and then tombstones a document`() = runTest {
        remote.pages.add(
            SyncPullResponseDto(
                listOf(
                    SyncChangeDto(
                        1, "DOCUMENT", "s2", 1, "CREATE", "2026-01-01T00:00:00Z", false,
                        mapOf(
                            "title" to "Remote lease", "originalFilename" to "lease.pdf",
                            "mimeType" to "application/pdf", "documentType" to "PDF",
                            "processingStatus" to "READY",
                        ),
                    ),
                ),
                "c1", false, 1,
            ),
        )
        engine.sync(now = 5_000L)
        assertNotNull(db.documentDao().bySyncId("s2"))
        assertEquals("Remote lease", db.documentDao().bySyncId("s2")!!.title)

        remote.pages.add(
            SyncPullResponseDto(
                listOf(
                    SyncChangeDto(2, "DOCUMENT", "s2", 2, "DELETE", "2026-01-02T00:00:00Z", true),
                ),
                "c2", false, 2,
            ),
        )
        engine.sync(now = 6_000L)
        assertNotNull(db.documentDao().bySyncId("s2")!!.deletedAt)
    }

    private suspend fun seed(id: String, syncId: String) {
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.NEVER_SYNCED))
        db.documentDao().upsert(DocumentEntity(
            id = id, contentHash = "hash", name = "lease.pdf", title = "Lease",
            mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/lease.pdf",
            type = "PDF", state = "READY", summary = null, checksum = null,
            createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
            syncStatus = "PENDING", version = 1, syncId = syncId,
        ))
    }

    private suspend fun enqueue(id: String, documentId: String, syncId: String) {
        db.syncOperationDao().enqueue(
            SyncOperationEntity(
                id = id, entityType = "DOCUMENT", entityId = documentId,
                operationType = "UPSERT", payload = "{\"title\":\"Local\"}",
                attemptCount = 0, status = "PENDING", lastError = null,
                createdAt = 2_000L, updatedAt = 2_000L, syncId = syncId,
            ),
        )
    }

    private class FakeRemote : SyncRemote {
        var pushed = SyncPushResponseDto(emptyList(), "2026-01-01T00:00:00Z")
        val pages = ArrayDeque<SyncPullResponseDto>()

        override suspend fun push(request: SyncPushRequestDto) = pushed
        override suspend fun pull(cursor: String?, limit: Int) =
            pages.removeFirstOrNull() ?: SyncPullResponseDto(emptyList(), cursor.orEmpty(), false, 0)

        override suspend fun registerDevice(request: RegisterDeviceRequestDto) =
            DeviceDto(request.deviceId, request.name, request.platform, request.appVersion,
                "2026-01-01T00:00:00Z", null, true)
    }
}
