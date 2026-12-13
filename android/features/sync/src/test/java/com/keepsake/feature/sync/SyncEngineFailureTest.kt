package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.SyncStateEntity
import com.keepsake.core.network.ApiCaller
import com.keepsake.core.network.SyncOutcomeDto
import com.keepsake.core.network.SyncPullResponseDto
import com.keepsake.core.network.SyncPushRequestDto
import com.keepsake.core.network.SyncPushResponseDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncEngineFailureTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }

    private class FakeRemote : SyncRemote {
        var registrationError: Exception? = null
        var pushError: Exception? = null
        var pullError: Exception? = null
        var pushOutcomes = listOf<SyncOutcomeDto>()

        override suspend fun push(request: SyncPushRequestDto): SyncPushResponseDto {
            pushError?.let { throw it }
            return SyncPushResponseDto(pushOutcomes, "2026-01-01T00:00:00Z")
        }
        override suspend fun pull(cursor: String?, limit: Int): SyncPullResponseDto {
            pullError?.let { throw it }
            return SyncPullResponseDto(emptyList(), cursor.orEmpty(), false, 0)
        }
        override suspend fun registerDevice(request: com.keepsake.core.network.RegisterDeviceRequestDto): com.keepsake.core.network.DeviceDto {
            registrationError?.let { throw it }
            return com.keepsake.core.network.DeviceDto(request.deviceId, "Device", "android", "1.0", "2026-01-01T00:00:00Z", null, true)
        }
    }

    private lateinit var remote: FakeRemote
    private lateinit var engine: SyncEngine

    @After
    fun tearDown() = db.close()

    @Test
    fun `a connection error during registration falls back to offline`() = runTest {
        remote = FakeRemote().apply { registrationError = java.io.IOException("offline") }
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(state = SyncEngine.NEVER_SYNCED))

        val result = engine.sync(now = 1_000L)

        assertEquals(SyncEngine.OFFLINE, result.state)
        assertNull(db.syncStateDao().get()?.deviceId)
    }

    @Test
    fun `rejected outcomes persist permanent outbox failures`() = runTest {
        remote = FakeRemote().apply {
            pushOutcomes = listOf(
                SyncOutcomeDto("op-1", "VALIDATION_REJECTED", null, null, "SYNC_PAYLOAD_INVALID"),
                SyncOutcomeDto("op-2", "UNAUTHORIZED", null, null, "UNAUTHORIZED"),
            )
        }
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.NEVER_SYNCED))

        val result = engine.sync(now = 1_000L)

        assertEquals(SyncEngine.UP_TO_DATE, result.state)
    }

    @Test
    fun `a connection error during pull keeps the previous cursor`() = runTest {
        remote = FakeRemote().apply { pullError = java.io.IOException("offline") }
        engine = SyncEngine(db, remote, ApiCaller(), Json { ignoreUnknownKeys = true })
        db.syncStateDao().upsert(SyncStateEntity(deviceId = "device", state = SyncEngine.UP_TO_DATE, cursor = "c0"))

        val result = engine.sync(now = 1_000L)

        assertEquals(SyncEngine.OFFLINE, result.state)
        assertEquals("c0", db.syncStateDao().get()?.cursor)
    }
}

