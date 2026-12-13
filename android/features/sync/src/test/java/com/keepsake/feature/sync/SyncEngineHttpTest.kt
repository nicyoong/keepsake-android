package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.SyncOperationEntity
import com.keepsake.core.database.SyncStateEntity
import com.keepsake.core.network.ApiCaller
import com.keepsake.core.network.SyncOutcomeDto
import com.keepsake.core.network.SyncPushResponseDto
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncEngineHttpTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }

    private class FakeRemote : SyncRemote {
        var pushError: Exception? = null
        var pullError: Exception? = null
        var pushOutcomes = listOf<SyncOutcomeDto>()

        override suspend fun push(request: com.keepsake.core.network.SyncPushRequestDto): SyncPushResponseDto {
            pushError?.let { throw it }
            return SyncPushResponseDto(pushOutcomes, "2026-01-01T00:00:00Z")
        }
        override suspend fun pull(cursor: String?, limit: Int): com.keepsake.core.network.SyncPullResponseDto {
            pullError?.let { throw it }
            return com.keepsake.core.network.SyncPullResponseDto(emptyList(), cursor.orEmpty(), false, 0)
        }
        override suspend fun registerDevice(request: com.keepsake.core.network.RegisterDeviceRequestDto): com.keepsake.core.network.DeviceDto =
            com.keepsake.core.network.DeviceDto(request.deviceId, "Device", "android", "1.0", "2026-01-01T00:00:00Z", null, true)
    }

    private lateinit var remote: FakeRemote
    private lateinit var engine: SyncEngine

    @After
    fun tearDown() = db.close()

    @Test
    fun `an unauthorized push marks the account state`() = runTest {
        remote = FakeRemote().apply { pushError = httpException(401) }
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.NEVER_SYNCED))
        enqueue()

        val result = engine.sync(now = 1_000L)

        assertEquals(SyncEngine.AUTH_REQUIRED, result.state)
    }

    @Test
    fun `an http failure during pull reports the failure state`() = runTest {
        remote = FakeRemote().apply { pullError = httpException(500) }
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.UP_TO_DATE, cursor = "c0"))

        val result = engine.sync(now = 1_000L)

        assertEquals(SyncEngine.FAILED, result.state)
    }

    private suspend fun enqueue() {
        db.documentDao().upsert(DocumentEntity(
            id = "d1", contentHash = "hash", name = "lease.pdf", title = "Lease",
            mimeType = "application/pdf", fileSize = 10, storagePath = "/tmp/lease.pdf",
            type = "PDF", state = "READY", summary = null, checksum = null,
            createdAt = 1_000L, updatedAt = 1_000L, deletedAt = null,
            syncStatus = "PENDING", version = 1, syncId = "s1",
        ))
        db.syncOperationDao().enqueue(SyncOperationEntity(
            id = "op-1", entityType = "DOCUMENT", entityId = "d1", operationType = "UPSERT",
            payload = "{\"title\":\"Local\"}", attemptCount = 0, status = "PENDING",
            lastError = null, createdAt = 2_000L, updatedAt = 2_000L, syncId = "s1",
        ))
    }

    private fun httpException(status: Int): retrofit2.HttpException {
        val response = mockk<retrofit2.Response<SyncPushResponseDto>>(relaxed = true)
        every { response.code() } returns status
        return retrofit2.HttpException(response)
    }
}
