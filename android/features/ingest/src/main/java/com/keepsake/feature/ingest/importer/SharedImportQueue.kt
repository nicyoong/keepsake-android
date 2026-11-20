package com.keepsake.feature.ingest.importer

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Holds content URIs sent by another application until the library consumes them. */
@Singleton
class SharedImportQueue @Inject constructor() {
    private val pending = MutableStateFlow<List<String>>(emptyList())

    fun offer(uris: List<String>) {
        if (uris.isNotEmpty()) pending.update { it + uris }
    }

    fun hasPending(): Boolean = pending.value.isNotEmpty()

    /** Returns the pending URIs and clears the queue, so a file is imported once. */
    fun take(): List<String> {
        val current = pending.value
        pending.value = emptyList()
        return current
    }
}
