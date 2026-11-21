package com.keepsake.feature.ingest

import android.content.Context
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.ingest.DocumentFileStorage
import com.keepsake.domain.ingest.DocumentImporter
import com.keepsake.domain.ingest.IngestDocument
import com.keepsake.domain.ingest.IngestionScheduler
import com.keepsake.domain.ingest.ReconcileIngestion
import com.keepsake.domain.ingest.ValidateIngestedDocument
import com.keepsake.domain.processing.StartProcessing
import com.keepsake.feature.ingest.importer.ContentUriImportSources
import com.keepsake.feature.ingest.importer.ImportSources
import com.keepsake.feature.ingest.storage.PrivateDocumentStorage
import com.keepsake.feature.ingest.work.WorkManagerIngestionScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object IngestionModule {

    @Provides
    @Singleton
    fun provideDocumentFileStorage(@ApplicationContext context: Context): DocumentFileStorage =
        PrivateDocumentStorage(context.filesDir)

    @Provides
    @Singleton
    fun provideIngestionScheduler(@ApplicationContext context: Context): IngestionScheduler =
        WorkManagerIngestionScheduler(context)

    @Provides
    @Singleton
    fun provideImportSources(@ApplicationContext context: Context): ImportSources =
        ContentUriImportSources(context.contentResolver)

    @Provides
    @Singleton
    fun provideIngestDocument(
        documents: DocumentRepository,
        storage: DocumentFileStorage,
        jobs: ProcessingJobRepository,
        scheduler: IngestionScheduler,
    ): IngestDocument = IngestDocument(documents, storage, jobs, scheduler)

    @Provides
    @Singleton
    fun provideDocumentImporter(ingest: IngestDocument): DocumentImporter = ingest

    @Provides
    @Singleton
    fun provideReconcileIngestion(
        storage: DocumentFileStorage,
        documents: DocumentRepository,
        scheduler: IngestionScheduler,
    ): ReconcileIngestion = ReconcileIngestion(storage, documents, scheduler)

    @Provides
    @Singleton
    fun provideValidateIngestedDocument(
        documents: DocumentRepository,
        jobs: ProcessingJobRepository,
        storage: DocumentFileStorage,
        startProcessing: StartProcessing,
    ): ValidateIngestedDocument =
        ValidateIngestedDocument(documents, jobs, storage, startProcessing)
}
