package com.keepsake.core.local

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides per-process, Keystore-wrapped keys. The concrete implementation is bound in
 * the app composition root; this module exposes the [KeyProvider] interface so that
 * `:domain` and `:features` never import Android Keystore directly.
 */
interface KeyProvider {
    val masterKeyAlias: String
}

@Module
@InstallIn(SingletonComponent::class)
object KeyProviderModule {
    @Provides
    @Singleton
    fun provide(): KeyProvider = DefaultKeyProvider()
}

internal class DefaultKeyProvider : KeyProvider {
    override val masterKeyAlias = "com.keepsake.app.keystore.master"
}
