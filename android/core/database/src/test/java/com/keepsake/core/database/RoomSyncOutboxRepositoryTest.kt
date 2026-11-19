package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.model.OutboxOperation
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomSyncOutboxRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val dao by lazy { db.syncOperationDao() }
    private val repository by lazy { RoomSyncOutboxRepository(dao) }

    @After
    fun tearDown() = db.close()

    private val operation = OutboxOperation(
        id = "o1",
        entityType = "DOCUMENT",
        entityId = "d1",
        operationType = "PUT",
        createdAt = 1_000L,
    )

    @Test
    fun `enqueued operations wait as pending with their payload`() = runTest {
        repository.enqueue(operation, "{\"title\":\"Lease\"}")

        val stored = dao.byId("o1")!!
        assertEquals("d1", stored.entityId)
        assertEquals(SyncOperationStatus.PENDING.name, stored.status)
        assertNull(stored.lastError)
        assertEquals(1, dao.countByStatus(SyncOperationStatus.PENDING.name))
    }
}
