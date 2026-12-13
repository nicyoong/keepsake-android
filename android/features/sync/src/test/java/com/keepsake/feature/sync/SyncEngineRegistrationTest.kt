package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.SyncStateEntity
import com.keepsake.core.network.ApiCaller
import com.keepsake.core.network.DeviceDto
import com.keepsake.core.network.RegisterDeviceRequestDto
import com.keepsake.core.network.SyncChangeDto
import com.keepsake.core.network.SyncPullResponseDto
import com.keepsake.core.network.SyncPushRequestDto
import com.keepsake.core.network.SyncPushResponseDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncEngineRegistrationTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }

    private class FakeRemote : SyncRemote {
        var pushed = SyncPushResponseDto(emptyList(), "2026-01-01T00:00:00Z")
        val pages = ArrayDeque<SyncPullResponseDto>()
        var registerCalls = 0

        override suspend fun push(request: SyncPushRequestDto) = pushed
        override suspend fun pull(cursor: String?, limit: Int) =
            pages.removeFirstOrNull() ?: SyncPullResponseDto(emptyList(), cursor.orEmpty(), false, 0)
        override suspend fun registerDevice(request: RegisterDeviceRequestDto): DeviceDto {
            registerCalls++
            return DeviceDto(request.deviceId, request.name, request.platform, request.appVersion, "2026-01-01T00:00:00Z", null, true)
        }
    }

    private lateinit var remote: FakeRemote
    private lateinit var engine: SyncEngine

    @After
    fun tearDown() = db.close()

    @Test
    fun `first sync registers the device and stores it`() = runTest {
        remote = FakeRemote()
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(state = SyncEngine.NEVER_SYNCED))
        remote.pages.add(SyncPullResponseDto(emptyList(), "c1", false, 1))

        val result = engine.sync(now = 5_000L)

        assertEquals(SyncEngine.UP_TO_DATE, result.state)
        assertEquals(1, remote.registerCalls)
        assertNotNull(db.syncStateDao().get()!!.deviceId)
    }

    @Test
    fun `a pull page updates an existing document`() = runTest {
        remote = FakeRemote()
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.NEVER_SYNCED, cursor = "c0"))
        db.documentDao().upsert(DocumentEntity(
            id = "d1", contentHash = "hash", name = "old.pdf", title = "Old",
            mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/old.pdf",
            type = "PDF", state = "READY", summary = null, checksum = null,
            createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
            syncStatus = "PENDING", version = 1, syncId = "s1",
        ))
        remote.pages.add(
            SyncPullResponseDto(
                listOf(
                    SyncChangeDto(
                        1, "DOCUMENT", "s1", 2, "UPDATE", "2026-01-01T00:00:00Z", false,
                        mapOf("title" to "New title", "documentType" to "PDF", "processingStatus" to "READY"),
                    ),
                ),
                "c1", false, 1,
            ),
        )

        val result = engine.sync(now = 5_000L)

        assertEquals(SyncEngine.UP_TO_DATE, result.state)
        assertEquals("New title", db.documentDao().bySyncId("s1")!!.title)
        assertEquals(2L, db.documentDao().bySyncId("s1")!!.serverVersion)
    }
}
