package com.keepsake.feature.ingest

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.ingest.DocumentImporter
import com.keepsake.domain.ingest.ReconcileIngestion
import com.keepsake.domain.ingest.ValidateIngestedDocument
import com.keepsake.domain.processing.StartProcessing
import com.keepsake.feature.ingest.importer.ContentUriImportSources
import com.keepsake.feature.ingest.storage.PrivateDocumentStorage
import com.keepsake.feature.ingest.work.WorkManagerIngestionScheduler
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IngestionModuleTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the provider functions build their implementations`() {
        val storage = IngestionModule.provideDocumentFileStorage(context)
        val scheduler = IngestionModule.provideIngestionScheduler(context)
        assertTrue(storage is PrivateDocumentStorage)
        assertTrue(scheduler is WorkManagerIngestionScheduler)
        assertTrue(IngestionModule.provideImportSources(context) is ContentUriImportSources)

        val documents = mockk<DocumentRepository>(relaxed = true)
        val jobs = mockk<ProcessingJobRepository>(relaxed = true)
        val ingest = IngestionModule.provideIngestDocument(documents, storage, jobs, scheduler)
        assertTrue(IngestionModule.provideDocumentImporter(ingest) is DocumentImporter)
        assertTrue(
            IngestionModule.provideReconcileIngestion(storage, documents, scheduler) is ReconcileIngestion,
        )
        assertTrue(
            IngestionModule.provideValidateIngestedDocument(
                documents,
                jobs,
                storage,
                mockk<StartProcessing>(relaxed = true),
            ) is ValidateIngestedDocument,
        )
    }
}
