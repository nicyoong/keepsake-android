package com.keepsake.domain.ingest

import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentImporterTest {

    @Test
    fun `the engine can be used through the importer contract`() = runTest {
        val importer: DocumentImporter = IngestDocument(
            documents = FakeDocumentRepository(),
            storage = FakeDocumentFileStorage(),
            jobs = FakeProcessingJobRepository(),
            scheduler = FakeIngestionScheduler(),
            newId = { "d1" },
        )

        val result = importer.import(TestFile("grant.pdf", PDF_BYTES))

        assertTrue(result is IngestionResult.Imported)
    }
}
