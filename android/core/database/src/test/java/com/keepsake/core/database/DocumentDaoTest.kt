package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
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
internal class DocumentDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val dao get() = db.documentDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a record is found by its stable sync identity`() = runTest {
        dao.upsert(doc("d1").copy(syncId = "sync-1"))

        assertEquals("d1", dao.bySyncId("sync-1")!!.id)
        assertEquals(1, dao.markSynced("d1", 4, 6_000L))
        assertEquals(4L, dao.byId("d1")!!.serverVersion)
    }

    @Test
    fun `document keeps identity and file metadata`() = runTest {
        dao.upsert(doc("d1"))

        val stored = dao.byId("d1")!!

        assertEquals("d1.pdf", stored.name)
        assertEquals("application/pdf", stored.mimeType)
        assertEquals(2_048L, stored.fileSize)
        assertEquals("PDF", stored.type)
        assertEquals("QUEUED", stored.state)
    }

    @Test
    fun `a new document is a local, version one record`() = runTest {
        dao.upsert(doc("d1"))

        val stored = dao.byId("d1")!!

        assertEquals("LOCAL", stored.syncStatus)
        assertEquals(1L, stored.version)
        assertEquals(stored.createdAt, stored.updatedAt)
        assertNull(stored.deletedAt)
    }

    @Test
    fun `active queries hide tombstones`() = runTest {
        dao.upsertAll(listOf(doc("d1"), doc("d2")))

        dao.softDelete("d1", 5_000L, "PENDING")

        assertEquals(listOf("d2"), dao.observeActive().first().map { it.id })
        assertEquals(1, dao.observeActiveCount().first())
        assertNull(dao.activeByContentHash("hash-d1"))
    }

    @Test
    fun `metadata update bumps version and marks the record pending`() = runTest {
        dao.upsert(doc("d1"))

        dao.updateMetadata("d1", "Renamed", "Summary", 9_000L, "PENDING")

        val stored = dao.byId("d1")!!
        assertEquals("Renamed", stored.title)
        assertEquals("Summary", stored.summary)
        assertEquals(9_000L, stored.updatedAt)
        assertEquals("PENDING", stored.syncStatus)
        assertEquals(2L, stored.version)
    }

    @Test
    fun `paged reads return stable slices in created order`() = runTest {
        dao.upsertAll(listOf(doc("d1", 1L), doc("d2", 2L), doc("d3", 3L)))

        assertEquals(listOf("d3", "d2"), dao.activePage(2, 0).map { it.id })
        assertEquals(listOf("d1"), dao.activePage(2, 2).map { it.id })
    }

    @Test
    fun `observed document follows updates`() = runTest {
        dao.upsert(doc("d1"))

        dao.updateMetadata("d1", "Renamed", null, 5_000L, "PENDING")

        assertEquals("Renamed", dao.observeById("d1").first()?.title)
    }
}

internal fun doc(id: String, createdAt: Long = 1_000L) = DocumentEntity(
    id = id,
    contentHash = "hash-$id",
    name = "$id.pdf",
    title = id,
    mimeType = "application/pdf",
    fileSize = 2_048L,
    storagePath = "/files/$id.pdf",
    type = "PDF",
    state = "QUEUED",
    summary = null,
    checksum = "sha256",
    createdAt = createdAt,
    updatedAt = createdAt,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)
