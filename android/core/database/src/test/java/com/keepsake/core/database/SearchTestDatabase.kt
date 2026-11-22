package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider

/**
 * An in-memory database on the same bundled SQLite build the app uses, so tests
 * exercise FTS5 instead of the platform SQLite that does not ship it.
 */
internal fun searchDatabase(): AppDatabase = Room.inMemoryDatabaseBuilder(
    ApplicationProvider.getApplicationContext<Context>(),
    AppDatabase::class.java,
)
    .setDriver(BundledSQLiteDriver())
    .addCallback(SearchIndexSchema.callback)
    .allowMainThreadQueries()
    .build()

internal fun documentEntity(
    id: String,
    title: String = "Document $id",
    name: String = "$id.pdf",
    deletedAt: Long? = null,
    createdAt: Long = 1_000L,
) = DocumentEntity(
    id = id,
    contentHash = "hash-$id",
    name = name,
    title = title,
    mimeType = "application/pdf",
    fileSize = 1_024L,
    storagePath = "/files/$name",
    type = "PDF",
    state = "READY",
    summary = null,
    checksum = null,
    createdAt = createdAt,
    updatedAt = createdAt,
    deletedAt = deletedAt,
    syncStatus = "LOCAL",
    version = 1L,
)

internal fun textChunk(
    documentId: String,
    id: String = "$documentId-c1",
    seq: Int = 1,
    page: Int? = 1,
    text: String,
) = TextChunkEntity(
    id = id,
    documentId = documentId,
    seq = seq,
    page = page,
    section = null,
    text = text,
    charStart = 0,
    charEnd = text.length,
    embeddingModel = null,
    createdAt = 1_000L,
)
