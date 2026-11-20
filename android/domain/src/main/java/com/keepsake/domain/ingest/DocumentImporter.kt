package com.keepsake.domain.ingest

/** Imports one source and reports streamed byte progress. */
interface DocumentImporter {
    suspend fun import(
        file: ImportableFile,
        onProgress: (ImportProgress) -> Unit = {},
    ): IngestionResult
}
