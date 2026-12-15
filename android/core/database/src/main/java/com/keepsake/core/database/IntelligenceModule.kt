package com.keepsake.core.database

import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.intelligence.AnalyzeDocument
import com.keepsake.domain.intelligence.CorrectDocumentCategory
import com.keepsake.domain.intelligence.IntelligenceRepository
import com.keepsake.domain.intelligence.IntelligenceReviewRepository
import com.keepsake.domain.intelligence.ReconcileDocumentPair
import com.keepsake.domain.intelligence.ReconcileRecentDocuments
import com.keepsake.domain.intelligence.ReconciliationRepository
import com.keepsake.domain.intelligence.ReviewField
import com.keepsake.domain.processing.ExtractionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object IntelligenceModule {
    @Provides
    @Singleton
    fun provideIntelligenceRepository(db: AppDatabase): IntelligenceRepository =
        RoomIntelligenceRepository(
            db, db.documentAnalysisDao(), db.extractedFieldDao(), db.eventDao(),
            db.entityDao(), db.documentEntityDao(), db.extractionRunDao(),
        )

    @Provides
    @Singleton
    fun provideIntelligenceReviewRepository(db: AppDatabase): IntelligenceReviewRepository =
        RoomIntelligenceReviewRepository(db.documentAnalysisDao(), db.extractedFieldDao())

    @Provides
    @Singleton
    fun provideAnalyzeDocument(
        documents: DocumentRepository,
        extractions: ExtractionRepository,
        repository: IntelligenceRepository,
    ): AnalyzeDocument = AnalyzeDocument(documents, extractions, repository)

    @Provides
    @Singleton
    fun provideReviewField(repository: IntelligenceReviewRepository): ReviewField =
        ReviewField(repository)

    @Provides
    @Singleton
    fun provideReconciliationRepository(db: AppDatabase): ReconciliationRepository =
        RoomReconciliationRepository(db.reconciliationFindingDao())

    @Provides
    @Singleton
    fun provideReconcileDocumentPair(
        intelligence: IntelligenceRepository,
        findings: ReconciliationRepository,
    ): ReconcileDocumentPair = ReconcileDocumentPair(intelligence, findings)

    @Provides
    @Singleton
    fun provideReconcileRecentDocuments(
        documents: DocumentRepository,
        pair: ReconcileDocumentPair,
    ): ReconcileRecentDocuments = ReconcileRecentDocuments(documents, pair)

    @Provides
    @Singleton
    fun provideCorrectDocumentCategory(
        repository: IntelligenceReviewRepository,
    ): CorrectDocumentCategory = CorrectDocumentCategory(repository)
}
