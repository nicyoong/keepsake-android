package com.keepsake.app

import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.usecase.DeleteDocument
import com.keepsake.domain.usecase.DeleteDocuments
import com.keepsake.domain.usecase.GetDocumentById
import com.keepsake.domain.usecase.ObserveLibraryCount
import com.keepsake.domain.usecase.ObserveLibraryPage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideObserveLibraryPage(documents: DocumentRepository): ObserveLibraryPage =
        ObserveLibraryPage(documents)

    @Provides
    @Singleton
    fun provideObserveLibraryCount(documents: DocumentRepository): ObserveLibraryCount =
        ObserveLibraryCount(documents)

    @Provides
    @Singleton
    fun provideDeleteDocuments(documents: DocumentRepository): DeleteDocuments =
        DeleteDocuments(documents)

    @Provides
    @Singleton
    fun provideGetDocumentById(documents: DocumentRepository): GetDocumentById =
        GetDocumentById(documents)

    @Provides
    @Singleton
    fun provideDeleteDocument(documents: DocumentRepository): DeleteDocument =
        DeleteDocument(documents)
}
