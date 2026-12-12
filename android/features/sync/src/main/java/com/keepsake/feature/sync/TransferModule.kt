package com.keepsake.feature.sync

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TransferModule {

    @Binds
    @Singleton
    abstract fun remote(impl: NetworkTransferRemote): TransferRemote

    companion object {
        @Provides
        @Singleton
        fun files(@ApplicationContext context: Context): TransferFileStore =
            TransferFileStore(File(context.filesDir, ""))
    }
}
