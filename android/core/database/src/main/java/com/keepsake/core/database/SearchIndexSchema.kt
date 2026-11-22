package com.keepsake.core.database

import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

/**
 * DDL for the derived full text index. These tables are not Room entities because
 * Room 2.7 cannot describe a FTS5 table, so the same statements run from the
 * migration, from the creation callback and from the open callback. Every
 * statement is idempotent, which lets an interrupted install repair itself.
 *
 * search_index is a regular FTS5 table: it stores its own copy of the indexed
 * text because snippet() and highlight() need the column values. The canonical
 * text stays in text_chunks and the index can always be rebuilt from it.
 * search_index_keys maps a stable string record id to the integer rowid, which
 * makes per document deletion a small lookup instead of a table scan.
 */
internal object SearchIndexSchema {
    const val INDEX_TABLE = "search_index"
    const val KEYS_TABLE = "search_index_keys"
    const val COLUMNS = "body, title, filename, metadata"

    val statements = listOf(
        "CREATE VIRTUAL TABLE IF NOT EXISTS search_index USING fts5(" +
            "$COLUMNS, " +
            "record_id UNINDEXED, document_id UNINDEXED, chunk_id UNINDEXED, " +
            "page UNINDEXED, category UNINDEXED, created_at UNINDEXED, " +
            "tokenize = 'unicode61 remove_diacritics 2', prefix = '2 3')",
        "CREATE TABLE IF NOT EXISTS search_index_keys (" +
            "rowId INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "recordId TEXT NOT NULL UNIQUE, " +
            "documentId TEXT NOT NULL, " +
            "category TEXT NOT NULL)",
        "CREATE INDEX IF NOT EXISTS index_search_index_keys_documentId " +
            "ON search_index_keys(documentId)",
    )

    /** Fills the index from text that is already stored, without changing it. */
    val populateStatements = listOf(
        "INSERT OR IGNORE INTO search_index_keys(recordId, documentId, category) " +
            "SELECT documentId || ':text:' || id, documentId, 'TEXT' FROM text_chunks",
        "INSERT OR IGNORE INTO search_index(rowid, body, title, filename, metadata, " +
            "record_id, document_id, chunk_id, page, category, created_at) " +
            "SELECT k.rowId, c.text, '', '', '', k.recordId, c.documentId, c.id, " +
            "c.page, 'TEXT', c.createdAt FROM text_chunks c " +
            "INNER JOIN search_index_keys k " +
            "ON k.recordId = c.documentId || ':text:' || c.id",
        "INSERT OR IGNORE INTO search_index_keys(recordId, documentId, category) " +
            "SELECT id || ':title', id, 'TITLE' FROM documents WHERE deletedAt IS NULL",
        "INSERT OR IGNORE INTO search_index(rowid, body, title, filename, metadata, " +
            "record_id, document_id, chunk_id, page, category, created_at) " +
            "SELECT k.rowId, '', d.title, '', '', k.recordId, d.id, NULL, " +
            "NULL, 'TITLE', d.createdAt FROM documents d " +
            "INNER JOIN search_index_keys k ON k.recordId = d.id || ':title' " +
            "WHERE d.deletedAt IS NULL",
        "INSERT OR IGNORE INTO search_index_keys(recordId, documentId, category) " +
            "SELECT id || ':filename', id, 'FILENAME' FROM documents WHERE deletedAt IS NULL",
        "INSERT OR IGNORE INTO search_index(rowid, body, title, filename, metadata, " +
            "record_id, document_id, chunk_id, page, category, created_at) " +
            "SELECT k.rowId, '', '', d.name, '', k.recordId, d.id, NULL, " +
            "NULL, 'FILENAME', d.createdAt FROM documents d " +
            "INNER JOIN search_index_keys k ON k.recordId = d.id || ':filename' " +
            "WHERE d.deletedAt IS NULL",
        "INSERT OR IGNORE INTO search_index_keys(recordId, documentId, category) " +
            "SELECT id || ':meta', id, 'METADATA' FROM documents WHERE deletedAt IS NULL",
        "INSERT OR IGNORE INTO search_index(rowid, body, title, filename, metadata, " +
            "record_id, document_id, chunk_id, page, category, created_at) " +
            "SELECT k.rowId, '', '', '', '', k.recordId, d.id, NULL, " +
            "NULL, 'METADATA', d.createdAt FROM documents d " +
            "INNER JOIN search_index_keys k ON k.recordId = d.id || ':meta' " +
            "WHERE d.deletedAt IS NULL",
    )

    fun create(db: SupportSQLiteDatabase) {
        statements.forEach(db::execSQL)
    }

    fun create(connection: SQLiteConnection) {
        statements.forEach { connection.execSQL(it) }
    }

    fun createAndPopulate(db: SupportSQLiteDatabase) {
        create(db)
        populateStatements.forEach(db::execSQL)
    }

    fun createAndPopulate(connection: SQLiteConnection) {
        create(connection)
        populateStatements.forEach { connection.execSQL(it) }
    }

    /**
     * Keeps the index tables present even if a database was created before them.
     * Room calls the SupportSQLiteDatabase overloads on the framework helper and
     * the SQLiteConnection overloads when a SQLiteDriver is configured, so both
     * are needed.
     */
    val callback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) = create(db)

        override fun onOpen(db: SupportSQLiteDatabase) = create(db)

        override fun onCreate(connection: SQLiteConnection) = create(connection)

        override fun onOpen(connection: SQLiteConnection) = create(connection)
    }
}
