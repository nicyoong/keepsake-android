package com.keepsake.feature.library.detail

import androidx.lifecycle.SavedStateHandle
import com.keepsake.core.model.Chunk
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.core.model.Tag
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.TagRepository
import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.processing.PageText
import com.keepsake.domain.processing.RetryProcessing
import com.keepsake.domain.processing.TextSource
import com.keepsake.domain.intelligence.AnalyzeDocument
import com.keepsake.domain.intelligence.CorrectDocumentCategory
import com.keepsake.domain.intelligence.IntelligenceRepository
import com.keepsake.domain.intelligence.ReviewField
import com.keepsake.domain.intelligence.FieldAction
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind
import com.keepsake.domain.intelligence.ReconciliationRepository
import com.keepsake.domain.usecase.DeleteDocument
import com.keepsake.domain.usecase.GetDocumentById
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DocumentDetailViewModelTest {

    private val store = mockk<DocumentRepository>()
    private val tags = mockk<TagRepository>()
    private val extractions = mockk<ExtractionRepository>()
    private val jobs = mockk<ProcessingJobRepository>()
    private val retryProcessing = mockk<RetryProcessing>()
    private val intelligence = mockk<IntelligenceRepository>()
    private val analyzeDocument = mockk<AnalyzeDocument>(relaxed = true)
    private val reviewField = mockk<ReviewField>(relaxed = true)
    private val correctCategory = mockk<CorrectDocumentCategory>(relaxed = true)
    private val reconciliation = mockk<ReconciliationRepository>()

    private fun viewModel() = DocumentDetailViewModel(
        SavedStateHandle(mapOf(ARGUMENT_ID to "d1")),
        GetDocumentById(store),
        DeleteDocument(store),
        tags,
        extractions,
        jobs,
        retryProcessing,
        intelligence,
        analyzeDocument,
        reviewField,
        correctCategory,
        reconciliation,
    )

    private fun finding(message: String = "Total amount differs: 120.00 and 130.00") =
        ReconciliationFinding(
            ReconciliationKind.CONFLICTING_AMOUNT,
            IssueSeverity.REVIEW,
            "total_amount",
            message,
            FieldReference("d1", "f1", "total_amount", "Total amount", "120.00", "EUR"),
            FieldReference("d2", "f2", "total_amount", "Total amount", "130.00", "EUR"),
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { tags.observeTagsForDocument("d1") } returns flowOf(listOf(Tag("t1", "rent")))
        coEvery { extractions.observePages("d1") } returns flowOf(emptyList())
        coEvery { extractions.observeChunks("d1") } returns flowOf(emptyList())
        coEvery { jobs.observeJobs("d1") } returns flowOf(emptyList())
        coEvery { intelligence.observe("d1") } returns flowOf(null)
        every { reconciliation.observeForDocument("d1") } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a stored document is shown`() = runTest {
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.byId("d1") } returns document

        val state = viewModel().uiState.first { !it.isLoading }

        assertEquals(document, state.document)
        assertEquals(listOf("rent"), state.tags.map { it.name })
    }

    @Test
    fun `extracted pages and their chunks are exposed`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { extractions.observePages("d1") } returns flowOf(
            listOf(PageText(1, "Lease text", TextSource.EMBEDDED)),
        )
        coEvery { extractions.observeChunks("d1") } returns flowOf(
            listOf(Chunk("c1", "d1", 0, 1, null, "Lease text", 0, 10, null, 1L)),
        )

        val state = viewModel().uiState.first { it.pages.isNotEmpty() }

        assertEquals("Lease text", state.pages.single().text)
        assertEquals(1, state.chunks.size)
        assertEquals(1, state.extractedPageCount)
    }

    @Test
    fun `a failed job offers a retry`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { jobs.observeJobs("d1") } returns flowOf(
            listOf(
                ProcessingJob(
                    id = "d1-extract", documentId = "d1", type = ProcessingJobType.EXTRACT,
                    status = ProcessingJobStatus.FAILED, stage = "FAILED",
                    lastError = "bad xref", errorCategory = "CORRUPT_DOCUMENT",
                ),
            ),
        )
        coEvery { retryProcessing("d1") } returns true

        val viewModel = viewModel()
        val state = viewModel.uiState.first { it.processing != null }
        assertTrue(state.processing!!.canRetry)
        assertEquals("bad xref", state.processing.error)

        viewModel.retry()

        coVerify { retryProcessing("d1") }
    }

    @Test
    fun `analysis and review actions reach their use cases`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { analyzeDocument("d1") } returns true
        coEvery { reviewField.confirm("d1", "f1") } returns true
        val viewModel = viewModel()
        viewModel.uiState.first { !it.isLoading }
        viewModel.analyze()
        coVerify { analyzeDocument("d1") }
        viewModel.review("f1", FieldAction.CONFIRM)
        coVerify { reviewField.confirm("d1", "f1") }
    }

    @Test
    fun `stored findings are shown with the other document title`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.byId("d2") } returns Document("d2", "hash2", "bill.pdf", DocType.PDF, 1L)
        every { reconciliation.observeForDocument("d1") } returns flowOf(listOf(finding()))

        val state = viewModel().uiState.first { it.findings.isNotEmpty() }

        assertEquals(ReconciliationKind.CONFLICTING_AMOUNT, state.findings.single().kind)
        assertEquals("bill.pdf", state.findingTitles["d2"])
    }

    @Test
    fun `findings refresh when the stored list changes`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.byId("d2") } returns Document("d2", "hash2", "bill.pdf", DocType.PDF, 1L)
        val stored = MutableStateFlow(listOf(finding(message = "Old finding")))
        every { reconciliation.observeForDocument("d1") } returns stored
        val viewModel = viewModel()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.uiState.first { it.findings.singleOrNull()?.message == "Old finding" }

        stored.value = listOf(finding(message = "New finding"))

        val state = viewModel.uiState.first {
            it.findings.singleOrNull()?.message == "New finding"
        }
        assertEquals("New finding", state.findings.single().message)
        collector.cancel()
    }

    @Test
    fun `a findings load failure is shown instead of the empty state`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        every { reconciliation.observeForDocument("d1") } returns flow {
            throw IllegalStateException("database is closed")
        }

        val state = viewModel().uiState.first { it.findingsErrorMessage != null }

        assertEquals("Could not load related findings", state.findingsErrorMessage)
        assertTrue(state.findings.isEmpty())
    }

    @Test
    fun `deleting the document reports that it is gone`() = runTest {
        coEvery { store.byId("d1") } returns Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
        coEvery { store.softDelete("d1", any()) } returns true

        val viewModel = viewModel()
        viewModel.uiState.first { !it.isLoading }

        viewModel.delete()

        viewModel.events.first()
    }
}
