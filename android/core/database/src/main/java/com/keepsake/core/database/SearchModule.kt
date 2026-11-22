package com.keepsake.core.database

import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.SearchDocuments
import com.keepsake.domain.search.SearchHistoryRepository
import com.keepsake.domain.search.SearchRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SearchModule {
    @Provides
    @Singleton
    fun provideSearchIndexDao(db: AppDatabase): SearchIndexDao = db.searchIndexDao()

    @Provides
    @Singleton
    fun provideSearchHistoryDao(db: AppDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    @Singleton
    fun provideSearchRepository(
        db: AppDatabase,
        index: SearchIndexDao,
    ): SearchRepository = RoomSearchRepository(
        index,
        SearchIndexWriter(
            db,
            index,
            db.documentDao(),
            db.chunkDao(),
            db.extractedFieldDao(),
            db.eventDao(),
        ),
    )

    @Provides
    @Singleton
    fun provideSearchHistoryRepository(
        db: AppDatabase,
        dao: SearchHistoryDao,
    ): SearchHistoryRepository = RoomSearchHistoryRepository(db, dao)

    @Provides
    @Singleton
    fun provideSearchDocuments(repository: SearchRepository): SearchDocuments =
        SearchDocuments(repository)

    @Provides
    @Singleton
    fun provideDocumentIndexer(writer: SearchIndexWriter): DocumentIndexer = writer
}
