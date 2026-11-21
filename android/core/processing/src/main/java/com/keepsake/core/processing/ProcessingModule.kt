package com.keepsake.core.processing

import android.content.Context
import com.keepsake.core.processing.image.ImageLoader
import com.keepsake.core.processing.ocr.MlKitOcrReader
import com.keepsake.core.processing.ocr.OcrReader
import com.keepsake.core.processing.pdf.AndroidPdfPageRenderer
import com.keepsake.core.processing.pdf.PdfBoxResources
import com.keepsake.core.processing.pdf.PdfPageRenderer
import com.keepsake.core.processing.work.WorkManagerProcessingScheduler
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.ingest.DocumentFileStorage
import com.keepsake.domain.processing.DocumentExtraction
import com.keepsake.domain.processing.DocumentTextExtractor
import com.keepsake.domain.processing.ExtractionCommitter
import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.processing.ProcessingCoordinator
import com.keepsake.domain.processing.ProcessingScheduler
import com.keepsake.domain.processing.ProcessingStateRecorder
import com.keepsake.domain.processing.ReconcileProcessing
import com.keepsake.domain.processing.RetryProcessing
import com.keepsake.domain.processing.StartProcessing
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ProcessingModule {

    @Provides
    @Singleton
    fun provideOcrReader(): OcrReader = MlKitOcrReader()

    @Provides
    @Singleton
    fun providePageRenderer(): PdfPageRenderer = AndroidPdfPageRenderer()

    @Provides
    @Singleton
    fun provideImageLoader(): ImageLoader = ImageLoader()

    @Provides
    @Singleton
    fun provideExtractor(
        ocr: OcrReader,
        renderer: PdfPageRenderer,
        images: ImageLoader,
        resources: PdfBoxResources,
    ): DocumentTextExtractor =
        AndroidDocumentTextExtractor(ocr, renderer, images, resources::ensureReady)

    @Provides
    @Singleton
    fun provideScheduler(@ApplicationContext context: Context): ProcessingScheduler =
        WorkManagerProcessingScheduler(context)

    @Provides
    @Singleton
    fun provideStartProcessing(
        jobs: ProcessingJobRepository,
        scheduler: ProcessingScheduler,
    ): StartProcessing = StartProcessing(jobs, scheduler)

    @Provides
    @Singleton
    fun provideRecorder(
        documents: DocumentRepository,
        jobs: ProcessingJobRepository,
    ): ProcessingStateRecorder = ProcessingStateRecorder(documents, jobs)

    @Provides
    @Singleton
    fun provideExtraction(
        documents: DocumentRepository,
        storage: DocumentFileStorage,
        extractor: DocumentTextExtractor,
    ): DocumentExtraction = DocumentExtraction(documents, storage, extractor)

    @Provides
    @Singleton
    fun provideCommitter(
        extractions: ExtractionRepository,
        recorder: ProcessingStateRecorder,
    ): ExtractionCommitter = ExtractionCommitter(extractions, recorder)

    @Provides
    @Singleton
    fun provideCoordinator(
        jobs: ProcessingJobRepository,
        extraction: DocumentExtraction,
        committer: ExtractionCommitter,
        recorder: ProcessingStateRecorder,
    ): ProcessingCoordinator = ProcessingCoordinator(jobs, extraction, committer, recorder)

    @Provides
    @Singleton
    fun provideReconcileProcessing(
        jobs: ProcessingJobRepository,
        scheduler: ProcessingScheduler,
    ): ReconcileProcessing = ReconcileProcessing(jobs, scheduler)

    @Provides
    @Singleton
    fun provideRetryProcessing(
        jobs: ProcessingJobRepository,
        scheduler: ProcessingScheduler,
    ): RetryProcessing = RetryProcessing(jobs, scheduler)
}
