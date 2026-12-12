package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.SyncOperationStatus
import com.keepsake.domain.model.OutboxOperation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun `a create followed by an update keeps one merged operation`() = runTest {
        repository.enqueue(operation, "{\"title\":\"Lease\"}")
        repository.enqueue(operation.copy(id = "o2", createdAt = 2_000L), "{\"notes\":\"Signed\"}")

        val stored = dao.nextBatch(10).single()
        assertEquals("o1", stored.id)
        assertEquals(0L, stored.baseServerVersion)
        assertTrue(stored.payload!!.contains("Lease") && stored.payload!!.contains("Signed"))
    }

    @Test
    fun `a create followed by a delete leaves no operation`() = runTest {
        repository.enqueue(operation, "{}")
        repository.enqueue(operation.copy(operationType = "DELETE"), null)

        assertTrue(dao.nextBatch(10).isEmpty())
    }

    @Test
    fun `an update followed by a delete keeps the server base version`() = runTest {
        repository.enqueue(operation.copy(baseServerVersion = 3), "{}")
        repository.enqueue(operation.copy(operationType = "DELETE"), null)

        val stored = dao.nextBatch(10).single()
        assertEquals("DELETE", stored.operationType)
        assertEquals(3L, stored.baseServerVersion)
    }

    @Test
    fun `failed attempts leave the queue pending for a retry`() = runTest {
        repository.enqueue(operation, null)

        assertTrue(repository.markFailed("o1", "offline", 2_000L))

        assertEquals(1, dao.countByStatus(SyncOperationStatus.FAILED.name))
        assertEquals(0, dao.countByStatus(SyncOperationStatus.PENDING.name))
        assertTrue(repository.observePending().first().isEmpty())
    }

    @Test
    fun `completing an operation drains it from the outbox`() = runTest {
        repository.enqueue(operation, null)
        repository.enqueue(operation.copy(id = "o2", entityId = "d2", createdAt = 2_000L), null)

        assertEquals(listOf("o1", "o2"), repository.observePending().first().map { it.id })

        repository.complete("o1")

        assertEquals(listOf("o2"), repository.observePending().first().map { it.id })
    }
}
