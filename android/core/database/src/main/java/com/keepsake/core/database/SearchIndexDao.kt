package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.SkipQueryVerification
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the FTS5 tables. The statements use [SkipQueryVerification]
 * because Room cannot model a FTS5 virtual table, and every value is bound as a
 * parameter, never concatenated.
 */
@Dao
@SkipQueryVerification
interface SearchIndexDao {
    @RawQuery
    suspend fun page(query: SupportSQLiteQuery): List<SearchRow>

    @Query(
        "INSERT OR IGNORE INTO search_index_keys(recordId, documentId, category) " +
            "VALUES (:recordId, :documentId, :category)",
    )
    suspend fun insertKey(recordId: String, documentId: String, category: String)

    @Query("SELECT rowId FROM search_index_keys WHERE recordId = :recordId")
    suspend fun keyRowId(recordId: String): Long?

    @Query(
        "INSERT OR REPLACE INTO search_index(" +
            "rowid, body, title, filename, metadata, record_id, document_id, " +
            "chunk_id, page, category, created_at) VALUES (" +
            ":rowId, :body, :title, :fileName, :metadata, :recordId, :documentId, " +
            ":chunkId, :page, :category, :createdAt)",
    )
    suspend fun putRecord(
        rowId: Long,
        body: String,
        title: String,
        fileName: String,
        metadata: String,
        recordId: String,
        documentId: String,
        chunkId: String?,
        page: Int?,
        category: String,
        createdAt: Long,
    )

    @Query(
        "DELETE FROM search_index WHERE rowid IN " +
            "(SELECT rowId FROM search_index_keys WHERE documentId = :documentId)",
    )
    suspend fun deleteRowsForDocument(documentId: String)

    @Query("DELETE FROM search_index_keys WHERE documentId = :documentId")
    suspend fun deleteKeysForDocument(documentId: String)

    @Query("DELETE FROM search_index")
    suspend fun clearRows()

    @Query("DELETE FROM search_index_keys")
    suspend fun clearKeys()

    @Query("SELECT COUNT(*) FROM search_index")
    suspend fun recordCount(): Int

    @Query("SELECT COUNT(DISTINCT document_id) FROM search_index")
    suspend fun indexedDocumentCount(): Int

    @Query(
        "SELECT COUNT(*) FROM documents d WHERE d.deletedAt IS NULL AND NOT EXISTS " +
            "(SELECT 1 FROM search_index_keys k WHERE k.documentId = d.id)",
    )
    suspend fun missingDocumentCount(): Int

    @Query(
        "SELECT COUNT(*) FROM search_index_keys k WHERE NOT EXISTS " +
            "(SELECT 1 FROM documents d WHERE d.id = k.documentId AND d.deletedAt IS NULL)",
    )
    suspend fun orphanDocumentCount(): Int

    @Query(
        "SELECT COUNT(*) FROM search_index s WHERE NOT EXISTS " +
            "(SELECT 1 FROM search_index_keys k WHERE k.rowId = s.rowid)",
    )
    suspend fun orphanRecordCount(): Int

    @Query("DELETE FROM search_index WHERE rowid IN (SELECT rowid FROM search_index WHERE rowid NOT IN (SELECT rowId FROM search_index_keys))")
    suspend fun deleteOrphanRows()

    @Query(
        "DELETE FROM search_index WHERE rowid IN (SELECT rowId FROM search_index_keys " +
            "WHERE documentId NOT IN (SELECT id FROM documents WHERE deletedAt IS NULL))",
    )
    suspend fun deleteRowsForOrphanKeys()

    @Query(
        "DELETE FROM search_index_keys WHERE documentId NOT IN " +
            "(SELECT id FROM documents WHERE deletedAt IS NULL)",
    )
    suspend fun deleteOrphanKeys()

    @Query("SELECT id FROM documents WHERE deletedAt IS NULL ORDER BY createdAt DESC")
    suspend fun activeDocumentIds(): List<String>

    @Query(
        "SELECT e.* FROM entities e INNER JOIN document_entities de ON de.entityId = e.id " +
            "WHERE de.documentId = :documentId AND e.deletedAt IS NULL ORDER BY e.canonicalName",
    )
    suspend fun entitiesForDocument(documentId: String): List<EntityRecord>

    @Query(
        "SELECT t.* FROM tags t INNER JOIN document_tags dt ON dt.tagId = t.id " +
            "WHERE dt.documentId = :documentId AND t.deletedAt IS NULL ORDER BY t.normalizedName",
    )
    suspend fun tagsForDocument(documentId: String): List<TagEntity>

    @Query("SELECT id, name AS label FROM tags WHERE deletedAt IS NULL ORDER BY normalizedName")
    suspend fun tagOptions(): List<SearchOptionRow>

    @Query(
        "SELECT id, canonicalName AS label FROM entities WHERE entityType = :type " +
            "AND deletedAt IS NULL ORDER BY canonicalName",
    )
    suspend fun entityOptions(type: String): List<SearchOptionRow>
}

/** One ranked document row returned by the raw FTS5 page query. */
data class SearchRow(
    val documentId: String,
    val title: String,
    val fileName: String,
    val docType: String,
    val state: String,
    val snippet: String?,
    val page: Int?,
    val chunkId: String?,
    val category: String,
    val score: Double,
    val rowId: Long,
    val createdAt: Long,
)

/** A filter value shown in the search filter sheet. */
data class SearchOptionRow(val id: String, val label: String)

/** History is a normal Room table, so it is modeled as an entity. */
data class SearchHistoryRow(val id: String, val query: String, val createdAt: Long)
