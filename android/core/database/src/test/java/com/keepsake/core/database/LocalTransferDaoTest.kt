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
internal class LocalTransferDaoTest {

    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val transfers get() = db.localTransferDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a transfer keeps its direction, source and progress`() = runTest {
        transfers.upsert(transfer("t1", "d1", "UPLOAD", "PENDING", 1_000L))
        val stored = transfers.byId("t1")!!

        assertEquals("UPLOAD", stored.direction)
        assertEquals("d1", stored.documentId)
        assertEquals(4_000L, stored.expectedSize)
        assertEquals(1, transfers.observeActiveCount().first())
    }

    @Test
    fun `completed parts survive a new transfer read`() = runTest {
        transfers.upsert(transfer("t1", "d1", "UPLOAD", "UPLOADING", 1_000L))
        transfers.upsertPart(TransferPartEntity("t1", 2, 4, "b", "e2", 2_000L))
        transfers.upsertPart(TransferPartEntity("t1", 1, 4, "a", "e1", 2_000L))

        assertEquals(listOf(1, 2), transfers.parts("t1").map { it.partNumber })
        assertEquals(8L, transfers.parts("t1").sumOf { it.size })
    }

    @Test
    fun `a completed transfer leaves the active count`() = runTest {
        transfers.upsert(transfer("t1", "d1", "DOWNLOAD", "PENDING", 1_000L))
        transfers.updateState("t1", "COMPLETED", null, 2_000L)

        assertEquals(0, transfers.observeActiveCount().first())
        assertEquals("COMPLETED", transfers.byId("t1")!!.state)
    }

    @Test
    fun `a failed attempt records its category and attempt count`() = runTest {
        transfers.upsert(transfer("t1", "d1", "UPLOAD", "PENDING", 1_000L))
        transfers.updateState("t1", "PENDING", "NETWORK", 2_000L, attempts = 1)

        val stored = transfers.byId("t1")!!
        assertEquals("NETWORK", stored.lastError)
        assertEquals(1, stored.attemptCount)
        assertEquals(2_000L, stored.updatedAt)
    }

    private fun transfer(
        id: String,
        documentId: String,
        direction: String,
        state: String,
        createdAt: Long,
    ) = LocalTransferEntity(
        id = id, documentId = documentId, direction = direction, state = state,
        remoteDocumentId = "remote-$documentId", versionNumber = null, sessionId = null,
        filename = "lease.pdf", mimeType = "application/pdf", expectedSize = 4_000,
        sha256 = "a".repeat(64), partSize = 0, expectedParts = 0, bytesTransferred = 0,
        attemptCount = 0, lastError = null, createdAt = createdAt, updatedAt = createdAt,
    )
}
