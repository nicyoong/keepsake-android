package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: DocumentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DocumentEntity>)

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun byId(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE syncId = :syncId LIMIT 1")
    suspend fun bySyncId(syncId: String): DocumentEntity?

    @Query(
        "UPDATE documents SET serverVersion = :version, syncStatus = 'SYNCED', updatedAt = :at " +
            "WHERE id = :id",
    )
    suspend fun markSynced(id: String, version: Long, at: Long): Int

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("SELECT * FROM documents WHERE id = :id")
    fun observeById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun activePage(limit: Int, offset: Int): List<DocumentEntity>

    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    suspend fun all(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE deletedAt IS NULL AND state = :state ORDER BY createdAt DESC")
    fun observeByState(state: String): Flow<List<DocumentEntity>>

    @Query(
        "SELECT * FROM documents WHERE deletedAt IS NULL AND state = :state " +
            "ORDER BY createdAt LIMIT :limit",
    )
    suspend fun byState(state: String, limit: Int): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE contentHash = :hash AND deletedAt IS NULL LIMIT 1")
    suspend fun activeByContentHash(hash: String): DocumentEntity?

    @Query("SELECT COUNT(*) FROM documents WHERE deletedAt IS NULL")
    fun observeActiveCount(): Flow<Int>

    @Query(
        "SELECT * FROM documents WHERE deletedAt IS NULL " +
            "AND (:type IS NULL OR type = :type) " +
            "AND (:state IS NULL OR state = :state) " +
            "AND (:search IS NULL OR title LIKE :search ESCAPE '\\' " +
            "OR name LIKE :search ESCAPE '\\') " +
            "AND (:createdFrom IS NULL OR createdAt >= :createdFrom) " +
            "AND (:tagId IS NULL OR id IN " +
            "(SELECT documentId FROM document_tags WHERE tagId = :tagId)) " +
            "ORDER BY " +
            "CASE WHEN :sort = 'RECENT' THEN createdAt END DESC, " +
            "CASE WHEN :sort = 'OLDEST' THEN createdAt END ASC, " +
            "CASE WHEN :sort = 'NAME_ASC' THEN title END COLLATE NOCASE ASC, " +
            "CASE WHEN :sort = 'NAME_DESC' THEN title END COLLATE NOCASE DESC, " +
            "CASE WHEN :sort = 'LARGEST' THEN fileSize END DESC, " +
            "CASE WHEN :sort = 'SMALLEST' THEN fileSize END ASC, " +
            "id ASC LIMIT :limit OFFSET :offset",
    )
    fun observeLibraryPage(
        search: String?,
        type: String?,
        state: String?,
        createdFrom: Long?,
        tagId: String?,
        sort: String,
        limit: Int,
        offset: Int,
    ): Flow<List<DocumentEntity>>

    @Query(
        "SELECT COUNT(*) FROM documents WHERE deletedAt IS NULL " +
            "AND (:type IS NULL OR type = :type) " +
            "AND (:state IS NULL OR state = :state) " +
            "AND (:search IS NULL OR title LIKE :search ESCAPE '\\' " +
            "OR name LIKE :search ESCAPE '\\') " +
            "AND (:createdFrom IS NULL OR createdAt >= :createdFrom) " +
            "AND (:tagId IS NULL OR id IN " +
            "(SELECT documentId FROM document_tags WHERE tagId = :tagId))",
    )
    fun observeLibraryCount(
        search: String?,
        type: String?,
        state: String?,
        createdFrom: Long?,
        tagId: String?,
    ): Flow<Int>

    @Query(
        "UPDATE documents SET deletedAt = :deletedAt, updatedAt = :deletedAt, " +
            "syncStatus = :syncStatus, version = version + 1 WHERE id = :id",
    )
    suspend fun softDelete(id: String, deletedAt: Long, syncStatus: String): Int

    @Query(
        "UPDATE documents SET deletedAt = :deletedAt, updatedAt = :deletedAt, " +
            "syncStatus = :syncStatus, version = version + 1 " +
            "WHERE id IN (:ids) AND deletedAt IS NULL",
    )
    suspend fun softDeleteMany(ids: List<String>, deletedAt: Long, syncStatus: String): Int

    @Query(
        "UPDATE documents SET state = :state, updatedAt = :updatedAt, " +
            "syncStatus = :syncStatus, version = version + 1 " +
            "WHERE id = :id AND deletedAt IS NULL",
    )
    suspend fun updateState(
        id: String,
        state: String,
        updatedAt: Long,
        syncStatus: String,
    ): Int

    @Query(
        "UPDATE documents SET title = :title, summary = :summary, updatedAt = :updatedAt, " +
            "syncStatus = :syncStatus, version = version + 1 WHERE id = :id",
    )
    suspend fun updateMetadata(
        id: String,
        title: String,
        summary: String?,
        updatedAt: Long,
        syncStatus: String,
    ): Int

    @Query("UPDATE documents SET syncId = :syncId WHERE id = :id")
    suspend fun setSyncId(id: String, syncId: String): Int
}

@Dao
interface ChunkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TextChunkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TextChunkEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<TextChunkEntity>)

    @Query("DELETE FROM text_chunks WHERE documentId = :documentId")
    suspend fun deleteForDocument(documentId: String): Int

    @Query("SELECT * FROM text_chunks WHERE documentId = :documentId ORDER BY seq")
    suspend fun byDocument(documentId: String): List<TextChunkEntity>

    @Query("SELECT * FROM text_chunks WHERE documentId = :documentId ORDER BY seq")
    fun observeByDocument(documentId: String): Flow<List<TextChunkEntity>>

    @Query("SELECT * FROM text_chunks WHERE id = :id")
    suspend fun byId(id: String): TextChunkEntity?

    @Query("SELECT COUNT(*) FROM text_chunks WHERE documentId = :documentId")
    suspend fun count(documentId: String): Int
}
