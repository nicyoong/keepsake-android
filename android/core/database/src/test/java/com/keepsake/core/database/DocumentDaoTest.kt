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
    fun `document keeps identity and naming`() = runTest {
        dao.upsert(DocumentEntity("d1", "hash-1", "lease.pdf", "Lease agreement", "application/pdf", 2_048L, "/files/d1.pdf", "PDF", "QUEUED", null, "sha256", 1_000L))
        val stored = dao.byId("d1")!!
        assertEquals("lease.pdf", stored.name)
        assertEquals("Lease agreement", stored.title)
        assertEquals("application/pdf", stored.mimeType)
        assertEquals(2_048L, stored.fileSize)
        assertEquals("PDF", stored.type)
        assertEquals("QUEUED", stored.state)
    }
}
