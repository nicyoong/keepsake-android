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
import com.keepsake.core.network.SyncOutcomeDto
import com.keepsake.core.network.SyncPullResponseDto
import com.keepsake.core.network.SyncPushRequestDto
import com.keepsake.core.network.SyncPushResponseDto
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
internal class SyncEngineAcceptedOutcomeTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }

    private class FakeRemote : SyncRemote {
        var pushed = SyncPushResponseDto(emptyList(), "2026-01-01T00:00:00Z")
        val pages = ArrayDeque<SyncPullResponseDto>()

        override suspend fun push(request: SyncPushRequestDto) = pushed
        override suspend fun pull(cursor: String?, limit: Int) =
            pages.removeFirstOrNull() ?: SyncPullResponseDto(emptyList(), cursor.orEmpty(), false, 0)
        override suspend fun registerDevice(request: RegisterDeviceRequestDto) =
            DeviceDto(request.deviceId, request.name, request.platform, request.appVersion, "2026-01-01T00:00:00Z", null, true)
    }

    private lateinit var remote: FakeRemote
    private lateinit var engine: SyncEngine

    @After
    fun tearDown() = db.close()

    @Test
    fun `an accepted outcome with a version marks the document synced`() = runTest {
        remote = FakeRemote()
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.NEVER_SYNCED))
        db.documentDao().upsert(DocumentEntity(
            id = "d1", contentHash = "hash", name = "lease.pdf", title = "Lease",
            mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/lease.pdf",
            type = "PDF", state = "READY", summary = null, checksum = null,
            createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
            syncStatus = "PENDING", version = 1, syncId = "s1",
        ))
        db.syncOperationDao().enqueue(SyncOperationEntity(
            id = "op-1", entityType = "DOCUMENT", entityId = "d1", operationType = "UPSERT",
            payload = "{\"title\":\"Lease\"}", attemptCount = 0, status = "PENDING",
            lastError = null, createdAt = 2_000L, updatedAt = 2_000L, syncId = "s1",
        ))
        remote.pushed = SyncPushResponseDto(
            listOf(SyncOutcomeDto("op-1", "ACCEPTED", 3)), "2026-01-01T00:00:00Z",
        )
        remote.pages.add(SyncPullResponseDto(emptyList(), "c1", false, 1))

        val result = engine.sync(now = 5_000L)

        assertEquals(SyncEngine.UP_TO_DATE, result.state)
        assertEquals(3L, db.documentDao().byId("d1")!!.serverVersion)
        assertEquals(SyncEngine.SYNCED, db.documentDao().byId("d1")!!.syncStatus)
        assertTrue(db.syncOperationDao().nextBatch(10).isEmpty())
    }
}
