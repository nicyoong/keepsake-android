package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.TagRepository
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
            .addMigrations(*KeepsakeMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun provideDocumentDao(db: AppDatabase): DocumentDao =
        db.documentDao()

    @Provides
    @Singleton
    fun provideDocumentRepository(documentDao: DocumentDao): DocumentRepository =
        LocalDocumentRepository(documentDao)

    @Provides
    @Singleton
    fun provideTagRepository(db: AppDatabase): TagRepository =
        RoomTagRepository(db, db.tagDao())

}
