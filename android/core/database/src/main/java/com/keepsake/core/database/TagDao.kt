package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TagEntity)

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun byId(id: String): TagEntity?

    @Query("SELECT * FROM tags WHERE deletedAt IS NULL ORDER BY normalizedName")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE normalizedName = :normalizedName AND deletedAt IS NULL LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun link(link: DocumentTagCrossRef)

    @Query(
        "SELECT t.* FROM tags t INNER JOIN document_tags dt ON dt.tagId = t.id " +
            "WHERE dt.documentId = :documentId AND t.deletedAt IS NULL ORDER BY t.normalizedName",
    )
    fun observeForDocument(documentId: String): Flow<List<TagEntity>>

    @Query("SELECT COUNT(*) FROM document_tags WHERE documentId = :documentId")
    suspend fun countForDocument(documentId: String): Int

    @Query("DELETE FROM document_tags WHERE documentId = :documentId AND tagId = :tagId")
    suspend fun unlink(documentId: String, tagId: String): Int

    @Query(
        "SELECT dt.documentId AS documentId, t.id AS tagId, t.name AS name, " +
            "t.createdAt AS createdAt FROM tags t " +
            "INNER JOIN document_tags dt ON dt.tagId = t.id " +
            "WHERE dt.documentId IN (:documentIds) AND t.deletedAt IS NULL " +
            "ORDER BY t.normalizedName",
    )
    fun observeRowsForDocuments(documentIds: List<String>): Flow<List<DocumentTagRow>>
}

/** One tag of one document, used to decorate a page of library rows. */
data class DocumentTagRow(
    val documentId: String,
    val tagId: String,
    val name: String,
    val createdAt: Long,
)
