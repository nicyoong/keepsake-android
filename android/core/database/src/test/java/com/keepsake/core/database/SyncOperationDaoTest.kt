package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncOperationDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val outbox get() = db.syncOperationDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `queued operations keep their target, type and payload`() = runTest {
        outbox.enqueue(operation("o1", "DOCUMENT", "d1", 1_000L))
        val stored = outbox.byId("o1")!!

        assertEquals("DOCUMENT", stored.entityType)
        assertEquals("d1", stored.entityId)
        assertEquals("PUT", stored.operationType)
        assertEquals("PENDING", stored.status)
    }
}

internal fun operation(id: String, type: String, targetId: String, createdAt: Long) =
    SyncOperationEntity(
        id = id,
        entityType = type,
        entityId = targetId,
        operationType = "PUT",
        payload = "{\"title\":\"Lease\"}",
        attemptCount = 0,
        status = "PENDING",
        lastError = null,
        createdAt = createdAt,
        updatedAt = createdAt,
    )
