package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.SyncStatus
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
internal class LocalDocumentRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy { LocalDocumentRepository(db.documentDao()) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `stored rows map to domain documents`() = runTest {
        db.documentDao().upsert(doc("d1"))

        val document = repository.byId("d1")!!

        assertEquals("d1.pdf", document.name)
        assertEquals("application/pdf", document.mimeType)
        assertEquals(DocType.PDF, document.type)
        assertEquals(IngestState.QUEUED, document.state)
        assertEquals(SyncStatus.LOCAL, document.syncStatus)
        assertEquals(1L, document.version)
    }

    @Test
    fun `observable reads are newest first and respect the limit`() = runTest {
        db.documentDao().upsertAll(listOf(doc("d1", 1L), doc("d2", 2L), doc("d3", 3L)))

        assertEquals(listOf("d3", "d2", "d1"), repository.observeActive().first().map { it.id })
        assertEquals(listOf("d3", "d2"), repository.observeRecent(2).first().map { it.id })
    }

    @Test
    fun `import stores a queued document with a generated id`() = runTest {
        val imported = repository.import("/files/notes.txt")

        assertEquals("notes.txt", imported.name)
        assertEquals(IngestState.QUEUED, imported.state)
        assertEquals(1, repository.observeActive().first().size)
        assertEquals(imported.id, repository.byId(imported.id)?.id)
    }
}
