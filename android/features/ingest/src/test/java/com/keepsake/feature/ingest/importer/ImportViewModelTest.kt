package com.keepsake.feature.ingest.importer

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.ingest.DocumentImporter
import com.keepsake.domain.ingest.ImportProgress
import com.keepsake.domain.ingest.ImportableFile
import com.keepsake.domain.ingest.IngestionError
import com.keepsake.domain.ingest.IngestionResult
import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {
    private val importer = RecordingImporter()
    private val sources = MapSources()
    private val shared = SharedImportQueue()
    private val viewModel by lazy { ImportViewModel(importer, sources, shared) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `each file reports imported, duplicate and rejected`() = runTest {
        sources.byUri["a"] = Source("a.pdf")
        sources.byUri["b"] = Source("b.pdf")
        sources.byUri["c"] = Source("c.txt")
        importer.results["a.pdf"] = IngestionResult.Imported(document("d1"))
        importer.results["b.pdf"] = IngestionResult.Duplicate("d0", "Grant")
        importer.results["c.txt"] = IngestionResult.Rejected(IngestionError.UnsupportedFormat)

        viewModel.startImport(listOf("a", "b", "c"))

        val items = viewModel.uiState.value.items
        assertEquals(ImportStatus.IMPORTED, items[0].status)
        assertEquals(ImportStatus.DUPLICATE, items[1].status)
        assertEquals("Already in your library: Grant", items[1].message)
        assertEquals(ImportStatus.FAILED, items[2].status)
        assertEquals(false, viewModel.uiState.value.isRunning)
    }

    @Test
    fun `an unreadable source fails only that file`() = runTest {
        sources.byUri["a"] = Source("a.pdf")

        viewModel.startImport(listOf("missing", "a"))

        assertEquals(ImportStatus.FAILED, viewModel.uiState.value.items[0].status)
        assertEquals(ImportStatus.IMPORTED, viewModel.uiState.value.items[1].status)
    }

    @Test
    fun `shared content is imported once`() = runTest {
        sources.byUri["a"] = Source("a.pdf")
        shared.offer(listOf("a"))

        viewModel.importShared()
        viewModel.importShared()

        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals(ImportStatus.IMPORTED, viewModel.uiState.value.items.single().status)
        assertEquals(false, shared.hasPending())
    }

    @Test
    fun `cancelling marks waiting files as cancelled`() = runTest {
        sources.byUri["a"] = Source("a.pdf")
        sources.byUri["b"] = Source("b.pdf")
        importer.gate = CompletableDeferred()

        viewModel.startImport(listOf("a", "b"))
        viewModel.cancel()

        assertEquals(ImportStatus.CANCELLED, viewModel.uiState.value.items[0].status)
        assertEquals(ImportStatus.CANCELLED, viewModel.uiState.value.items[1].status)
        assertEquals(false, viewModel.uiState.value.isRunning)
    }

    private fun document(id: String) = Document(
        id = id, contentHash = "hash", name = "a.pdf", type = DocType.PDF, createdAt = 1L,
    )

    private class Source(override val displayName: String) : ImportableFile {
        override val declaredMimeType = "application/pdf"
        override val declaredSizeBytes: Long? = 3L
        override fun openStream(): InputStream = ByteArrayInputStream(byteArrayOf(1, 2, 3))
    }

    private class MapSources : ImportSources {
        val byUri = mutableMapOf<String, Source>()
        override fun file(uri: String): ImportableFile? = byUri[uri]
    }

    private class RecordingImporter : DocumentImporter {
        val results = mutableMapOf<String, IngestionResult>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun import(
            file: ImportableFile,
            onProgress: (ImportProgress) -> Unit,
        ): IngestionResult {
            onProgress(ImportProgress(1, 3))
            gate?.await()
            return results[file.displayName] ?: IngestionResult.Imported(
                Document("x", "hash", file.displayName, DocType.PDF, 1L),
            )
        }
    }
}
