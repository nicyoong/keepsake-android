package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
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

    @Test
    fun `pending operations are observed in creation order`() = runTest {
        outbox.enqueue(operation("o2", "TAG", "t1", 2_000L))
        outbox.enqueue(operation("o1", "DOCUMENT", "d1", 1_000L))
        outbox.enqueue(operation("o3", "DOCUMENT", "d2", 3_000L).copy(status = "COMPLETED"))

        assertEquals(listOf("o1", "o2"), outbox.observeByStatus("PENDING").first().map { it.id })
        assertEquals(2, outbox.countByStatus("PENDING"))
    }

    @Test
    fun `a failed attempt keeps the error and increments the retry count`() = runTest {
        outbox.enqueue(operation("o1", "DOCUMENT", "d1", 1_000L))

        outbox.recordAttempt("o1", "FAILED", "offline", 5_000L)

        val stored = outbox.byId("o1")!!
        assertEquals("FAILED", stored.status)
        assertEquals(1, stored.attemptCount)
        assertEquals("offline", stored.lastError)
        assertEquals(5_000L, stored.updatedAt)
    }

    @Test
    fun `a batch drains in deterministic sequence order`() = runTest {
        outbox.enqueue(operation("o2", "DOCUMENT", "d2", 2_000L).copy(localSequence = 2))
        outbox.enqueue(operation("o1", "DOCUMENT", "d1", 1_000L).copy(localSequence = 1))

        assertEquals(listOf("o1", "o2"), outbox.nextBatch(10).map { it.id })
        assertEquals(listOf("o1"), outbox.nextBatch(1).map { it.id })
    }

    @Test
    fun `a completed operation can be removed`() = runTest {
        outbox.enqueue(operation("o1", "DOCUMENT", "d1", 1_000L).copy(status = "COMPLETED"))

        outbox.remove("o1")

        assertEquals(0, outbox.countByStatus("COMPLETED"))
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
