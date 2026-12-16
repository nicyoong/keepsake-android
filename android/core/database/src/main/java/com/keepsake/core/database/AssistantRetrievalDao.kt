package com.keepsake.core.database
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
data class FieldRow(
    val fieldId: String, val documentId: String, val documentTitle: String, val documentVersion: Int,
    val documentCreatedAt: Long, val category: String?, val fieldName: String, val label: String,
    val value: String, val normalizedValue: String, val currency: String?, val confidence: String,
    val status: String, val pageNumber: Int?, val chunkId: String?, val evidenceText: String?,
)
data class DocumentRow(
    val documentId: String, val title: String, val summary: String?, val version: Int,
    val createdAt: Long, val category: String?,
)
data class EmbeddingChunkRow(
    val chunkId: String, val documentId: String, val modelId: String, val vectorJson: String,
    val page: Int?, val text: String, val documentTitle: String, val documentVersion: Int,
    val documentCreatedAt: Long, val category: String?,
)
@Dao
interface AssistantRetrievalDao {
    @Query(
        "SELECT f.id AS fieldId, f.documentId AS documentId, d.title AS documentTitle, d.version AS documentVersion, " +
            "d.createdAt AS documentCreatedAt, a.category AS category, f.fieldName AS fieldName, f.label AS label, " +
            "f.value AS value, f.normalizedValue AS normalizedValue, f.currency AS currency, f.confidence AS confidence, " +
            "f.status AS status, f.pageNumber AS pageNumber, f.chunkId AS chunkId, f.evidenceText AS evidenceText " +
            "FROM extracted_fields f JOIN documents d ON d.id = f.documentId " +
            "LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE d.deletedAt IS NULL AND (:fieldCount = 0 OR f.fieldName IN (:fieldNames)) " +
            "AND (:categoryCount = 0 OR a.category IN (:categories)) " +
            "AND (:docCount = 0 OR f.documentId IN (:documentIds)) " +
            "ORDER BY d.createdAt DESC, f.id ASC LIMIT :limit",
    )
    suspend fun fields(
        fieldNames: List<String>, fieldCount: Int, categories: List<String>, categoryCount: Int,
        documentIds: List<String>, docCount: Int, limit: Int,
    ): List<FieldRow>
    @Query(
        "SELECT d.id AS documentId, d.title AS title, d.summary AS summary, d.version AS version, " +
            "d.createdAt AS createdAt, a.category AS category FROM documents d " +
            "LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE d.deletedAt IS NULL AND (:docCount = 0 OR d.id IN (:documentIds)) " +
            "ORDER BY d.createdAt DESC LIMIT :limit",
    )
    suspend fun documents(documentIds: List<String>, docCount: Int, limit: Int): List<DocumentRow>
    @Query(
        "SELECT e.chunkId AS chunkId, e.documentId AS documentId, e.modelId AS modelId, e.vectorJson AS vectorJson, " +
            "t.page AS page, t.text AS text, d.title AS documentTitle, d.version AS documentVersion, " +
            "d.createdAt AS documentCreatedAt, a.category AS category FROM assistant_embeddings e " +
            "JOIN text_chunks t ON t.id = e.chunkId JOIN documents d ON d.id = e.documentId " +
            "LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE e.modelId = :modelId AND d.deletedAt IS NULL ORDER BY e.chunkId LIMIT :limit",
    )
    suspend fun embeddings(modelId: String, limit: Int): List<EmbeddingChunkRow>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveEmbeddings(rows: List<AssistantEmbeddingEntity>)
    @Query("DELETE FROM assistant_embeddings WHERE documentId = :documentId AND modelId = :modelId")
    suspend fun deleteEmbeddings(documentId: String, modelId: String)
    @Query("DELETE FROM assistant_embeddings WHERE modelId != :modelId")
    suspend fun deleteOtherModels(modelId: String)
    @Query("SELECT DISTINCT modelId FROM assistant_embeddings")
    suspend fun embeddingModels(): List<String>
}
