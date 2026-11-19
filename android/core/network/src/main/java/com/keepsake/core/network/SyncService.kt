package com.keepsake.core.network

import com.jakewharton.retrofit.RetryableConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

interface SyncService {
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideSyncService(): SyncService = SyncServiceNoop()
}

internal class SyncServiceNoop : SyncService
