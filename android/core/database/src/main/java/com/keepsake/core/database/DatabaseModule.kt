package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.ProcessingJobRepository
import com.keepsake.domain.SyncOutboxRepository
import com.keepsake.domain.TagRepository
import com.keepsake.domain.processing.ExtractionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .setDriver(BundledSQLiteDriver())
            .addCallback(SearchIndexSchema.callback)
            .addMigrations(*KeepsakeMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun provideDocumentDao(db: AppDatabase): DocumentDao =
        db.documentDao()

    @Provides
    @Singleton
    fun provideDocumentRepository(db: AppDatabase): DocumentRepository =
        LocalDocumentRepository(db, db.documentDao())

    @Provides
    @Singleton
    fun provideChunkDao(db: AppDatabase): ChunkDao = db.chunkDao()

    @Provides
    @Singleton
    fun provideExtractedFieldDao(db: AppDatabase): ExtractedFieldDao = db.extractedFieldDao()

    @Provides
    @Singleton
    fun provideEventDao(db: AppDatabase): EventDao = db.eventDao()

    @Provides
    @Singleton
    fun provideTagRepository(db: AppDatabase): TagRepository =
        RoomTagRepository(db, db.tagDao())

    @Provides
    @Singleton
    fun provideProcessingJobDao(db: AppDatabase): ProcessingJobDao =
        db.processingJobDao()

    @Provides
    @Singleton
    fun provideProcessingJobRepository(dao: ProcessingJobDao): ProcessingJobRepository =
        RoomProcessingJobRepository(dao)

    @Provides
    @Singleton
    fun provideExtractionRepository(db: AppDatabase): ExtractionRepository =
        RoomExtractionRepository(db, db.extractedPageDao(), db.chunkDao())

    @Provides
    @Singleton
    fun provideSyncOperationDao(db: AppDatabase): SyncOperationDao =
        db.syncOperationDao()

    @Provides
    @Singleton
    fun provideSyncOutboxRepository(dao: SyncOperationDao): SyncOutboxRepository =
        RoomSyncOutboxRepository(dao)
}
