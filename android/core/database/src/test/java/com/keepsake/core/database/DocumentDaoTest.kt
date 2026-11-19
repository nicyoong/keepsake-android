package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
