package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GraphRelationshipDao {
    /** Machine extraction never replaces an existing edge with the same triple. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(rows: List<RelationshipEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(row: RelationshipEntity): Long

    /** Explicit writes replace the row with this id, including user edits. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: RelationshipEntity)

    @Query("SELECT * FROM graph_relationships WHERE id = :id")
    suspend fun byId(id: String): RelationshipEntity?

    @Query(
        "SELECT * FROM graph_relationships WHERE sourceNodeId = :nodeId " +
            "OR targetNodeId = :nodeId ORDER BY relationType, id LIMIT :limit",
    )
    suspend fun around(nodeId: String, limit: Int): List<RelationshipEntity>

    @Query(
        "SELECT * FROM graph_relationships WHERE sourceNodeId = :nodeId " +
            "OR targetNodeId = :nodeId ORDER BY relationType, id LIMIT :limit",
    )
    fun observeAround(nodeId: String, limit: Int): Flow<List<RelationshipEntity>>

    @Query(
        "SELECT * FROM graph_relationships WHERE sourceNodeId IN (:nodeIds) " +
            "OR targetNodeId IN (:nodeIds) ORDER BY relationType, id LIMIT :limit",
    )
    suspend fun aroundMany(nodeIds: Set<String>, limit: Int): List<RelationshipEntity>

    @Query(
        "SELECT * FROM graph_relationships WHERE sourceNodeId = :nodeId " +
            "ORDER BY relationType, id LIMIT :limit",
    )
    suspend fun outgoing(nodeId: String, limit: Int): List<RelationshipEntity>

    @Query(
        "SELECT * FROM graph_relationships WHERE targetNodeId = :nodeId " +
            "ORDER BY relationType, id LIMIT :limit",
    )
    suspend fun incoming(nodeId: String, limit: Int): List<RelationshipEntity>

    @Query(
        "SELECT * FROM graph_relationships WHERE sourceNodeId = :source " +
            "AND targetNodeId = :target AND relationType = :type LIMIT 1",
    )
    suspend fun byTriple(source: String, target: String, type: String): RelationshipEntity?

    @Query("SELECT * FROM graph_relationships WHERE documentId = :documentId ORDER BY id")
    suspend fun byDocument(documentId: String): List<RelationshipEntity>

    @Query("SELECT * FROM graph_relationships ORDER BY id")
    suspend fun all(): List<RelationshipEntity>

    @Query(
        "UPDATE graph_relationships SET verificationStatus = :status, provenance = 'USER', " +
            "extractionMethod = 'USER', updatedAt = :at, version = version + 1 WHERE id = :id",
    )
    suspend fun setVerification(id: String, status: String, at: Long): Int

    @Query(
        "UPDATE graph_relationships SET relationType = :type, verificationStatus = :status, " +
            "provenance = 'USER', extractionMethod = 'USER', updatedAt = :at, " +
            "version = version + 1 WHERE id = :id",
    )
    suspend fun setType(id: String, type: String, status: String, at: Long): Int

    @Query("DELETE FROM graph_relationships WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query(
        "DELETE FROM graph_relationships WHERE sourceNodeId = :nodeId " +
            "OR targetNodeId = :nodeId",
    )
    suspend fun deleteAround(nodeId: String): Int

    @Query("DELETE FROM graph_relationships WHERE documentId = :documentId")
    suspend fun deleteForDocument(documentId: String): Int

    /** Reprocessing replaces only what a machine run wrote, never a user decision. */
    @Query(
        "DELETE FROM graph_relationships WHERE documentId = :documentId " +
            "AND provenance = 'MACHINE'",
    )
    suspend fun deleteMachineForDocument(documentId: String): Int

    @Query("SELECT COUNT(*) FROM graph_relationships")
    suspend fun count(): Int

    @Query(
        "SELECT sourceNodeId, targetNodeId, relationType FROM graph_relationships " +
            "GROUP BY sourceNodeId, targetNodeId, relationType HAVING COUNT(*) > 1",
    )
    suspend fun duplicateKeys(): List<RelationshipDuplicateKey>
}

/** A triple that appears more than once, reported by the integrity check. */
data class RelationshipDuplicateKey(
    val sourceNodeId: String,
    val targetNodeId: String,
    val relationType: String,
)
