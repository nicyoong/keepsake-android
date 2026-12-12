package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.SyncStatus
import com.keepsake.domain.library.LibraryFilter
import com.keepsake.domain.library.LibraryQuery
import com.keepsake.domain.library.LibrarySort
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
internal class LocalDocumentRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy {
        LocalDocumentRepository(
            db, db.documentDao(),
            SyncChangeRecorder(db.documentDao(), RoomSyncOutboxRepository(db.syncOperationDao())),
        )
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a metadata edit is queued with its base version`() = runTest {
        repository.create(doc("d1").toModelForTest())

        repository.updateMetadata("d1", "Renamed", null, 5_000L)

        val queued = db.syncOperationDao().nextBatch(10).single()
        assertEquals("d1", queued.entityId)
        assertEquals("UPSERT", queued.operationType)
    }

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

    @Test
    fun `soft delete keeps a tombstone and hides the document`() = runTest {
        db.documentDao().upsert(doc("d1"))

        assertEquals(true, repository.softDelete("d1", 9_000L))

        assertEquals(emptyList<String>(), repository.observeActive().first().map { it.id })
        val tombstone = repository.byId("d1")!!
        assertEquals(9_000L, tombstone.deletedAt)
        assertEquals(SyncStatus.PENDING, tombstone.syncStatus)
        assertEquals(2L, tombstone.version)
    }

    @Test
    fun `content hash finds only an active document`() = runTest {
        db.documentDao().upsert(doc("d1").copy(contentHash = "sha-abc"))

        assertEquals("d1", repository.byContentHash("sha-abc")?.id)
        assertNull(repository.byContentHash("sha-other"))

        repository.softDelete("d1", 9_000L)
        assertNull(repository.byContentHash("sha-abc"))
    }

    @Test
    fun `create stores a described document once`() = runTest {
        val document = doc("d1").toModelForTest()

        assertEquals(true, repository.create(document))
        assertEquals(false, repository.create(document))
        assertEquals(listOf("d1"), repository.observeActive().first().map { it.id })
        assertEquals("hash-d1", repository.byId("d1")?.contentHash)
    }

    @Test
    fun `a state change bumps the version and ignores tombstones`() = runTest {
        db.documentDao().upsert(doc("d1"))

        assertEquals(true, repository.markState("d1", IngestState.READY, 9_000L))
        assertEquals(IngestState.READY, repository.byId("d1")?.state)
        assertEquals(2L, repository.byId("d1")?.version)
        assertEquals(false, repository.markState("missing", IngestState.READY, 9_000L))

        repository.softDelete("d1", 10_000L)
        assertEquals(false, repository.markState("d1", IngestState.FAILED, 11_000L))
    }

    @Test
    fun `queued documents are listed for recovery`() = runTest {
        db.documentDao().upsertAll(
            listOf(doc("d1"), doc("d2").copy(state = "READY"), doc("d3").copy(deletedAt = 5L)),
        )

        assertEquals(listOf("d1"), repository.pendingIngest().map { it.id })
    }

    @Test
    fun `metadata updates mark the document pending and bump its version`() = runTest {
        db.documentDao().upsert(doc("d1"))

        assertEquals(true, repository.updateMetadata("d1", "Renamed", "Summary", 9_000L))

        val updated = repository.byId("d1")!!
        assertEquals("Renamed", updated.title)
        assertEquals("Summary", updated.summary)
        assertEquals(SyncStatus.PENDING, updated.syncStatus)
        assertEquals(2L, updated.version)
        assertEquals(false, repository.softDelete("missing", 9_000L))
    }

    @Test
    fun `library pages sort, filter, count and delete in bulk`() = runTest {
        db.documentDao().upsertAll(
            listOf(
                doc("d1", 1L).copy(title = "Lease"),
                doc("d2", 2L).copy(title = "Invoice", type = "IMG"),
                doc("d3", 3L).copy(title = "Alpha"),
            ),
        )

        val byName = LibraryQuery(sort = LibrarySort.NAME_ASC)
        assertEquals(
            listOf("d3", "d2"),
            repository.observeLibraryPage(byName, limit = 2, offset = 0).first().map { it.id },
        )
        assertEquals(2, repository.observeLibraryCount(LibraryQuery(search = "a")).first())
        assertEquals(
            2,
            repository.observeLibraryCount(LibraryQuery(filter = LibraryFilter(type = DocType.PDF)))
                .first(),
        )

        assertEquals(2, repository.softDeleteMany(listOf("d1", "d2", "gone"), 9_000L))
        assertEquals(
            listOf("d3"),
            repository.observeLibraryPage(LibraryQuery(), limit = 10, offset = 0)
                .first().map { it.id },
        )
        assertEquals(0, repository.softDeleteMany(emptyList(), 9_000L))
    }

    private fun DocumentEntity.toModelForTest(): Document = Document(
        id = id,
        contentHash = contentHash,
        name = name,
        title = title,
        mimeType = mimeType,
        fileSize = fileSize,
        storagePath = storagePath,
        type = DocType.valueOf(type),
        state = IngestState.valueOf(state),
        createdAt = createdAt,
    )
}
